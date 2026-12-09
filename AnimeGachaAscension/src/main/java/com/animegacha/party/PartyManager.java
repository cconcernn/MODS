package com.animegacha.party;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.ai.CompanionMode;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.character.relationship.BondManager;
import com.animegacha.character.relationship.DialogueManager;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.registry.ModEntities;
import com.animegacha.util.Lang;
import com.animegacha.util.SafeTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Team management and the life cycle of physical companion entities. All operations validate ownership and limits on
 * the server. A character can exist at most once per owner (token system in {@link CompanionWorldData}).
 */
public final class PartyManager {
    private PartyManager() {}

    public static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    @Nullable
    public static CompanionEntity findActive(ServerPlayer player, ResourceLocation id) {
        PlayerData.ActiveSummon s = AGCapabilities.get(player).active.get(id);
        if (s == null) return null;
        for (ServerLevel level : player.server.getAllLevels()) {
            Entity e = level.getEntity(s.entity());
            if (e instanceof CompanionEntity c && c.isAlive()) return c;
        }
        return null;
    }

    public static int activeCount(PlayerData d) {
        return d.active.size();
    }

    // ------------------------------------------------------------------ summon / recall

    public static boolean summon(ServerPlayer player, ResourceLocation id) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        CharacterDefinition def = AGData.CHARACTERS.get(id);
        if (p == null || def == null) {
            player.displayClientMessage(Lang.tr("msg.not_owned"), true);
            return false;
        }
        if (!com.animegacha.character.progression.Progression.canSummon(d.rank, def)) {
            player.displayClientMessage(Lang.tr("msg.rank_locked", def.name(),
                    com.animegacha.character.progression.Progression.requiredRank(def).name()), true);
            return false;
        }
        if (p.isRecovering(now(player))) {
            long secs = (p.recoveryUntil - now(player)) / 20;
            player.displayClientMessage(Lang.tr("msg.recovering", def.name(), secs), true);
            return false;
        }
        if (d.active.containsKey(id)) {
            CompanionEntity existing = findActive(player, id);
            if (existing != null) {
                if (existing.level() != player.level() || existing.distanceToSqr(player) > 32 * 32) {
                    existing.discard();
                    CompanionWorldData.get(player.server).release(player.getUUID(), id);
                    d.active.remove(id);
                } else {
                    SafeTeleport.nearOwner(existing, player);
                    return true;
                }
            } else {
                // stale entry (entity in unloaded chunk): invalidate it, the old entity removes itself when loaded
                CompanionWorldData.get(player.server).release(player.getUUID(), id);
                d.active.remove(id);
            }
        }
        if (d.active.size() >= AGConfig.MAX_ACTIVE_COMPANIONS.get()) {
            player.displayClientMessage(Lang.tr("msg.too_many_active", AGConfig.MAX_ACTIVE_COMPANIONS.get()), true);
            return false;
        }
        if (!com.animegacha.character.progression.Progression.fitsTeam(d, def)) {
            player.displayClientMessage(Lang.tr("msg.team_full",
                    com.animegacha.character.progression.Progression.usedCapacity(d),
                    com.animegacha.character.progression.Progression.capacity(d.rank),
                    com.animegacha.character.progression.Progression.teamCost(def)), true);
            return false;
        }
        CompanionEntity e = spawn(player, p, def);
        if (e == null) return false;
        d.resummonOnLogin.remove(id);
        d.markDirty();
        return true;
    }

    @Nullable
    private static CompanionEntity spawn(ServerPlayer player, CharacterProgress p, CharacterDefinition def) {
        ServerLevel level = player.serverLevel();
        CompanionEntity e = ModEntities.COMPANION.get().create(level);
        if (e == null) return null;
        e.setCharacter(def.id);
        e.setOwnerUUID(player.getUUID());
        e.setCostume(p.costume);
        e.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        SafeTeleport.nearOwner(e, player);
        UUID token = CompanionWorldData.get(player.server).newToken(player.getUUID(), def.id);
        e.setToken(token);
        e.applyOwner(AGCapabilities.get(player).rank, p.stage);
        e.applyProgress(p.level, p.awakening, p.bond, p.equipment);
        e.setHealth(e.getMaxHealth());
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        CompanionMode mode = p.mode == CompanionMode.WAIT || p.mode == CompanionMode.WANDER ? CompanionMode.FOLLOW : p.mode;
        level.addFreshEntity(e);
        e.setMode(mode);
        p.mode = mode;
        AGCapabilities.get(player).active.put(def.id, new PlayerData.ActiveSummon(e.getUUID(), token));
        level.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1, e.getZ(), 40, 0.4, 0.8, 0.4, 0.4);
        level.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1, e.getZ(), 10, 0.3, 0.6, 0.3, 0.05);
        level.playSound(null, e.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.0F, 1.2F);
        e.triggerAnim(CompanionAnimations.ACTION, "greet");
        DialogueManager.event(e, player, "greeting", 0);
        return e;
    }

    public static boolean recall(ServerPlayer player, ResourceLocation id) {
        PlayerData d = AGCapabilities.get(player);
        if (!d.active.containsKey(id)) return false;
        CompanionEntity e = findActive(player, id);
        if (e != null) {
            DialogueManager.event(e, player, "recall", 0);
            e.poof();
            e.discard();
        }
        CompanionWorldData.get(player.server).release(player.getUUID(), id);
        d.active.remove(id);
        d.resummonOnLogin.remove(id);
        d.markDirty();
        return true;
    }

    public static int recallAll(ServerPlayer player) {
        List<ResourceLocation> ids = new ArrayList<>(AGCapabilities.get(player).active.keySet());
        ids.forEach(id -> recall(player, id));
        return ids.size();
    }

    public static void summonParty(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        // members that are already active are passed to summon() too: it brings them to the owner, or
        // re-creates them when their entity sits in an unloaded chunk (e.g. left waiting far away)
        for (ResourceLocation id : new ArrayList<>(d.party)) {
            if (!d.active.containsKey(id) && d.active.size() >= AGConfig.MAX_ACTIVE_COMPANIONS.get()) continue;
            summon(player, id);
        }
    }

    // ------------------------------------------------------------------ lifecycle events

    /** Followers leave with the owner (remembered for next login); waiting / base companions stay in the world. */
    public static void onLogout(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        for (ResourceLocation id : new ArrayList<>(d.active.keySet())) {
            CompanionEntity e = findActive(player, id);
            CharacterProgress p = d.character(id);
            boolean stays = e != null && !e.getMode().follows();
            if (stays) continue;
            if (e != null) e.discard();
            CompanionWorldData.get(player.server).release(player.getUUID(), id);
            d.active.remove(id);
            if (p != null) d.resummonOnLogin.add(id);
        }
        d.markDirty();
    }

    public static void onLogin(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        CompanionWorldData wd = CompanionWorldData.get(player.server);
        wd.takePendingRecovery(player.getUUID()).forEach((id, until) -> {
            CharacterProgress p = d.character(id);
            if (p != null) p.recoveryUntil = Math.max(p.recoveryUntil, until);
            d.active.remove(id);
        });
        // drop entries whose token is no longer valid (e.g. server crashed / admin removal)
        d.active.entrySet().removeIf(en -> !wd.isValid(player.getUUID(), en.getKey(), en.getValue().token()) || d.character(en.getKey()) == null);
        for (ResourceLocation id : new ArrayList<>(d.resummonOnLogin)) {
            if (d.character(id) != null) summon(player, id);
        }
        d.resummonOnLogin.clear();
        d.markDirty();
    }

    /** Followers are moved to the owner's new dimension / respawn point. */
    public static void bringFollowers(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        for (ResourceLocation id : new ArrayList<>(d.active.keySet())) {
            CompanionEntity e = findActive(player, id);
            if (e == null) continue;
            if (!e.getMode().follows()) continue;
            if (e.level() == player.level() && e.distanceToSqr(player) < 48 * 48) continue;
            e.discard();
            CompanionWorldData.get(player.server).release(player.getUUID(), id);
            d.active.remove(id);
            CharacterProgress p = d.character(id);
            CharacterDefinition def = AGData.CHARACTERS.get(id);
            if (p != null && def != null && !p.isRecovering(now(player))) {
                CompanionEntity ne = spawn(player, p, def);
                if (ne != null && player.level().dimension() != e.level().dimension()) DialogueManager.event(ne, player, "new_dimension", 0);
            }
        }
        d.markDirty();
    }

    public static void onCompanionDeath(CompanionEntity e) {
        if (e.getServer() == null || e.getOwnerUUID() == null || e.getCharacterId() == null) return;
        CompanionWorldData wd = CompanionWorldData.get(e.getServer());
        if (!wd.isValid(e.getOwnerUUID(), e.getCharacterId(), e.getToken())) return;
        wd.release(e.getOwnerUUID(), e.getCharacterId());
        long until = e.getServer().overworld().getGameTime() + AGConfig.RECOVERY_TICKS.get();
        ServerPlayer owner = e.getServer().getPlayerList().getPlayer(e.getOwnerUUID());
        if (owner != null) {
            PlayerData d = AGCapabilities.get(owner);
            CharacterProgress p = d.character(e.getCharacterId());
            if (p != null) p.recoveryUntil = until;
            d.active.remove(e.getCharacterId());
            d.markDirty();
            DialogueManager.say(e, owner, "defeat");
            CharacterDefinition def = e.definition();
            if (def != null) owner.sendSystemMessage(Lang.tr("msg.companion_down", def.name(), AGConfig.RECOVERY_TICKS.get() / 20).withStyle(s -> s.withColor(0xE0605A)));
        } else {
            wd.addPendingRecovery(e.getOwnerUUID(), e.getCharacterId(), until);
        }
    }

    /** Every 40 ticks per active companion: bond from time spent together. */
    public static void onCompanionHeartbeat(ServerPlayer owner, CompanionEntity e) {
        PlayerData d = AGCapabilities.get(owner);
        CharacterProgress p = d.character(e.getCharacterId());
        if (p == null) {
            e.discard();
            return;
        }
        p.activeTicks += 40;
        if (p.activeTicks % 1200 == 0) BondManager.add(owner, p.id, 2);
    }

    public static void alertAllies(ServerPlayer owner, CompanionEntity victim, LivingEntity attacker) {
        if (attacker == owner) return;
        AABB box = victim.getBoundingBox().inflate(16);
        for (CompanionEntity c : victim.level().getEntitiesOfClass(CompanionEntity.class, box,
                c -> c != victim && owner.getUUID().equals(c.getOwnerUUID()) && c.getTarget() == null)) {
            if (c.getMode() != CompanionMode.PASSIVE && c.getMode() != CompanionMode.WAIT && c.canAttack(attacker)) c.setTarget(attacker);
        }
    }

    // ------------------------------------------------------------------ settings

    public static void setMode(ServerPlayer player, ResourceLocation id, CompanionMode mode) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        if (p == null) return;
        p.mode = mode;
        CompanionEntity e = findActive(player, id);
        if (e != null) e.setMode(mode);
        d.markDirty();
    }

    public static boolean addToParty(ServerPlayer player, ResourceLocation id) {
        PlayerData d = AGCapabilities.get(player);
        if (d.character(id) == null || d.party.contains(id)) return false;
        if (d.party.size() >= AGConfig.MAX_PARTY_SIZE.get()) {
            player.displayClientMessage(Lang.tr("msg.party_full", AGConfig.MAX_PARTY_SIZE.get()), true);
            return false;
        }
        d.party.add(id);
        d.markDirty();
        return true;
    }

    public static boolean removeFromParty(ServerPlayer player, ResourceLocation id) {
        PlayerData d = AGCapabilities.get(player);
        boolean r = d.party.remove(id);
        if (r) d.markDirty();
        return r;
    }

    public static boolean revive(ServerPlayer player, ResourceLocation id) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        if (p == null || !p.isRecovering(now(player))) return false;
        p.recoveryUntil = 0;
        d.markDirty();
        return true;
    }

    public static int reviveAll(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        int n = 0;
        for (CharacterProgress p : d.collection.values()) {
            if (p.isRecovering(now(player))) {
                p.recoveryUntil = 0;
                n++;
            }
        }
        if (n > 0) {
            d.markDirty();
            player.displayClientMessage(Lang.tr("msg.revived", n), true);
            player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 30, 0.5, 0.8, 0.5, 0.2);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1F, 1.3F);
        }
        return n;
    }

    /** Moves the player's main-hand item into the character's equipment slot; returns the old item to the player. */
    public static boolean equip(ServerPlayer player, ResourceLocation id, int slot) {
        PlayerData d = AGCapabilities.get(player);
        CharacterProgress p = d.character(id);
        if (p == null || slot < 0 || slot >= CharacterProgress.EQUIP_SLOTS) return false;
        ItemStack held = player.getMainHandItem();
        ItemStack old = p.equipment[slot];
        p.equipment[slot] = held.isEmpty() ? ItemStack.EMPTY : held.split(held.getCount() > 1 && slot >= 2 ? 1 : held.getCount());
        if (!old.isEmpty() && !player.getInventory().add(old)) player.drop(old, false);
        d.markDirty();
        CompanionEntity e = findActive(player, id);
        if (e != null) e.applyProgress(p.level, p.awakening, p.bond, p.equipment);
        return true;
    }

    /** Re-applies owner rank / stage to every active companion (after a rank-up or config change). */
    public static void refreshAll(ServerPlayer player) {
        PlayerData d = AGCapabilities.get(player);
        for (ResourceLocation id : new ArrayList<>(d.active.keySet())) {
            CharacterProgress p = d.character(id);
            CompanionEntity e = findActive(player, id);
            if (p != null && e != null) {
                e.applyOwner(d.rank, p.stage);
                e.recalcStats();
            }
        }
    }

    // ------------------------------------------------------------------ temporary helpers (clones, summoned spirits)

    public static int countTemporaries(LivingEntity around, UUID owner) {
        return around.level().getEntitiesOfClass(CompanionEntity.class, around.getBoundingBox().inflate(64),
                c -> c.isTemporary() && owner.equals(c.getOwnerUUID())).size();
    }

    /**
     * Spawns a limited number of temporary, never-saved helpers (shadow clones or summoned spirits).
     */
    public static int spawnTemporaries(LivingEntity caster, UUID owner, ResourceLocation character, int count, int lifetime, int level, int awakening) {
        if (!(caster.level() instanceof ServerLevel sl)) return 0;
        int max = AGConfig.MAX_CLONES_PER_OWNER.get();
        int existing = countTemporaries(caster, owner);
        int n = Math.max(0, Math.min(count, max - existing));
        CharacterDefinition def = AGData.CHARACTERS.get(character);
        if (def == null) return 0;
        for (int i = 0; i < n; i++) {
            CompanionEntity c = ModEntities.COMPANION.get().create(sl);
            if (c == null) continue;
            c.setCharacter(character);
            c.setOwnerUUID(owner);
            c.makeTemporary(lifetime);
            double ang = caster.getRandom().nextDouble() * Math.PI * 2;
            BlockPos base = caster.blockPosition();
            c.moveTo(base.getX() + 0.5 + Math.cos(ang) * 1.5, base.getY(), base.getZ() + 0.5 + Math.sin(ang) * 1.5, caster.getYRot(), 0);
            if (caster instanceof CompanionEntity ce) c.applyOwner(ce.ownerRank(), ce.stage());
            c.applyProgress(Math.max(1, level), awakening, 0, null);
            c.setHealth(c.getMaxHealth() * 0.5F);
            c.setMode(CompanionMode.AGGRESSIVE);
            if (caster instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null) c.setTarget(m.getTarget());
            sl.addFreshEntity(c);
            sl.sendParticles(ParticleTypes.CLOUD, c.getX(), c.getY() + 1, c.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
        }
        return n;
    }
}
