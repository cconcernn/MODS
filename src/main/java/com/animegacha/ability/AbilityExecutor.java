package com.animegacha.ability;

import com.animegacha.ability.registry.AbilityTypes;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.FormDefinition;
import com.animegacha.character.relationship.DialogueManager;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.AGMath;
import com.animegacha.util.JsonUtil;
import com.animegacha.util.Lang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;

/** Validates and executes abilities for players (from keybinds) and companions (from AI). Server only. */
public final class AbilityExecutor {
    public static final TagKey<EntityType<?>> MAGICAL = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("animegacha", "magical"));

    public enum Result { OK, UNKNOWN, LOCKED, LEVEL, COOLDOWN, MANA, STAMINA, FAILED, DISABLED }

    private AbilityExecutor() {}

    // ------------------------------------------------------------------ players

    public static double playerDamageScale(ServerPlayer player, AbilityDefinition def) {
        PlayerData d = AGCapabilities.get(player);
        double scale = 1.0 + d.level * 0.01;
        if (AGConfig.PLAYER_STATS_ENABLED.get()) {
            if (def.isMagic()) {
                scale += AGMath.diminishing(d.stat(Stat.INT), AGConfig.MAGIC_PER_INT.get(), AGConfig.MAX_MAGIC_BONUS.get());
                scale += PlayerAbilities.bonus(d, "magic_damage");
            } else {
                scale += AGMath.diminishing(d.stat(Stat.STR), AGConfig.PHYS_ABILITY_PER_STR.get(), 3.0);
                scale += PlayerAbilities.bonus(d, "physical_damage");
            }
        }
        return scale * PlayerAbilities.upgrade(d, def.id, "damage");
    }

    public static int playerCooldown(ServerPlayer player, AbilityDefinition def) {
        PlayerData d = AGCapabilities.get(player);
        double cdr = Math.min(0.5, PlayerAbilities.bonus(d, "cooldown_reduction"));
        return (int) Math.max(5, Math.round(def.cooldown * AGConfig.ABILITY_COOLDOWN_MULTIPLIER.get() * PlayerAbilities.upgrade(d, def.id, "cooldown") * (1 - cdr)));
    }

    public static Result castPlayer(ServerPlayer player, ResourceLocation id) {
        AbilityDefinition def = AGData.ABILITIES.get(id);
        if (def == null) return Result.UNKNOWN;
        if (!AGConfig.PLAYER_STATS_ENABLED.get()) return Result.DISABLED;
        PlayerData d = AGCapabilities.get(player);
        if (!PlayerAbilities.available(d).contains(id)) return Result.LOCKED;
        if (d.level < def.requiredLevel) return Result.LEVEL;
        long now = player.level().getGameTime();
        if (d.cooldowns.getOrDefault(id, 0L) > now) return Result.COOLDOWN;
        double costMult = PlayerAbilities.upgrade(d, id, "cost");
        float mana = (float) (def.manaCost * costMult);
        float stamina = (float) (def.staminaCost * costMult);
        if (d.mana < mana) return Result.MANA;
        if (d.stamina < stamina) return Result.STAMINA;
        AbilityType type = AbilityTypes.get(def.type);
        if (type == null) return Result.UNKNOWN;
        LivingEntity target = null;
        if (player.getLastHurtMob() != null && player.getLastHurtMob().isAlive() && player.tickCount - player.getLastHurtMobTimestamp() < 100
                && player.distanceTo(player.getLastHurtMob()) <= def.range + 3) {
            target = player.getLastHurtMob();
        }
        // players aim with their crosshair: prefer what they look at
        LivingEntity looked = lookTarget(player, def.range + 2);
        if (looked != null) target = looked;
        AbilityContext ctx = new AbilityContext(player.serverLevel(), player, player, null, target, def,
                playerDamageScale(player, def), PlayerAbilities.upgrade(d, id, "duration"));
        if (!type.execute(ctx)) return Result.FAILED;
        d.mana -= mana;
        d.stamina -= stamina;
        d.cooldowns.put(id, now + playerCooldown(player, def));
        d.addCounter("abilities_used", 1);
        d.markDirty();
        d.resourcesDirty = true;
        player.swing(InteractionHand.MAIN_HAND, true);
        QuestManager.onAbilityUse(player, id);
        return Result.OK;
    }

    private static LivingEntity lookTarget(ServerPlayer player, double range) {
        var eye = player.getEyePosition();
        var look = player.getLookAngle();
        LivingEntity best = null;
        double bestDot = 0.92;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && com.animegacha.util.AbilityTargeting.isEnemy(player, e))) {
            var to = e.getEyePosition().subtract(eye);
            double dist = to.length();
            if (dist > range) continue;
            double dot = to.normalize().dot(look);
            if (dot > bestDot && player.hasLineOfSight(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    public static void sendResult(ServerPlayer player, AbilityDefinition def, Result r) {
        if (r == Result.OK || def == null) return;
        String key = switch (r) {
            case COOLDOWN -> "msg.ability_cooldown";
            case MANA -> "msg.ability_no_mana";
            case STAMINA -> "msg.ability_no_stamina";
            case LEVEL -> "msg.ability_level";
            case LOCKED -> "msg.ability_locked";
            case DISABLED -> "msg.ability_disabled";
            default -> "msg.ability_failed";
        };
        player.displayClientMessage(Lang.tr(key, def.name()), true);
    }

    // ------------------------------------------------------------------ companions

    public static double companionScale(CompanionEntity c) {
        FormDefinition f = c.currentForm();
        double formMult = f == null ? 1 : f.mult("attack");
        CharacterDefinition def = c.definition();
        // ability damage values in data are tuned for 5 stars; other rarities follow the damage hierarchy (3/5/7/10/14)
        double rarity = def == null ? 1 : com.animegacha.character.progression.Progression.rarityDamageFactor(def.rarity)
                * AGConfig.rarityStatScale(def.rarity) * com.animegacha.character.progression.Progression.sealDamage(def, c.ownerRank());
        return (1 + (c.getCompanionLevel() - 1) * 0.03) * (1 + 0.08 * c.getAwakening()) * formMult * rarity
                * com.animegacha.character.progression.Progression.finalBoost(c.getCompanionLevel()) * AGConfig.COMPANION_DAMAGE_MULTIPLIER.get();
    }

    private static AbilityContext companionCtx(CompanionEntity c, AbilityDefinition def, LivingEntity target) {
        return new AbilityContext((ServerLevel) c.level(), c, null, c, target, def, companionScale(c), 1.0);
    }

    public static boolean companionCanUse(CompanionEntity c, AbilityDefinition def, LivingEntity target) {
        AbilityType type = AbilityTypes.get(def.type);
        if (type == null) return false;
        return type.aiShouldUse(companionCtx(c, def, target));
    }

    public static boolean castCompanion(CompanionEntity c, AbilityDefinition def, LivingEntity target) {
        AbilityType type = AbilityTypes.get(def.type);
        if (type == null) return false;
        if (target != null) c.getLookControl().setLookAt(target, 30F, 30F);
        boolean ok = type.execute(companionCtx(c, def, target));
        if (ok) {
            c.abilityCooldowns.put(def.id, c.level().getGameTime() + Math.round(def.cooldown * AGConfig.ABILITY_COOLDOWN_MULTIPLIER.get()));
            c.triggerAnim(CompanionAnimations.ACTION, def.ultimate ? "ultimate" : def.animation);
            if (c.getOwnerPlayer() instanceof ServerPlayer sp && !c.isTemporary()) {
                DialogueManager.event(c, sp, def.ultimate ? "ultimate" : "battle_start", def.ultimate ? 0 : 400);
            }
        }
        return ok;
    }

    /** Character passives applied on a melee hit (lifesteal, burn...). Data-driven via passive ability bonuses. */
    public static void applyCompanionPassives(CompanionEntity c, Entity target) {
        CharacterDefinition def = c.definition();
        if (def == null || !(target instanceof LivingEntity victim)) return;
        for (ResourceLocation id : def.passives) {
            AbilityDefinition a = AGData.ABILITIES.get(id);
            if (a == null) continue;
            if (!com.animegacha.character.progression.Progression.abilityUnlocked(def, id, c.getCompanionLevel(), c.ownerRank(), c.isSealed())) continue;
            double life = a.bonuses.getOrDefault("lifesteal", 0.0);
            if (life > 0) c.heal((float) (c.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * life));
            double burn = a.bonuses.getOrDefault("ignite_seconds", 0.0);
            if (burn > 0) victim.setSecondsOnFire((int) burn);
        }
    }

    /** Passive regeneration etc. for companions, run from the event tick every 20 ticks. */
    public static void companionPassiveTick(CompanionEntity c) {
        CharacterDefinition def = c.definition();
        if (def == null) return;
        for (ResourceLocation id : def.passives) {
            AbilityDefinition a = AGData.ABILITIES.get(id);
            if (a == null) continue;
            if (!com.animegacha.character.progression.Progression.abilityUnlocked(def, id, c.getCompanionLevel(), c.ownerRank(), c.isSealed())) continue;
            double regen = a.bonuses.getOrDefault("regen", 0.0);
            if (regen > 0 && c.getHealth() < c.getMaxHealth()) c.heal((float) regen);
        }
    }

    // ------------------------------------------------------------------ hit hooks

    public static void onAbilityHit(AbilityContext ctx, LivingEntity victim, double amount) {
        applyOnHitEffects(ctx.caster, ctx.def, victim);
        if (ctx.player != null) {
            PlayerData d = AGCapabilities.get(ctx.player);
            double life = PlayerAbilities.bonus(d, "lifesteal");
            if (life > 0) ctx.player.heal((float) (amount * Math.min(0.3, life)));
        }
    }

    /** Antimagic & on-hit status effects shared by direct hits and projectiles. */
    public static void applyOnHitEffects(LivingEntity caster, AbilityDefinition def, LivingEntity victim) {
        if (JsonUtil.bool(def.params, "antimagic", false)) {
            // controlled antimagic: cancel this mod's stances and strip beneficial status effects; extra damage vs magical tag
            Stances.clear(victim, Stances.REFLECT);
            Stances.clear(victim, Stances.COUNTER);
            for (MobEffectInstance inst : new ArrayList<>(victim.getActiveEffects())) {
                if (inst.getEffect().getCategory() == MobEffectCategory.BENEFICIAL && !(victim instanceof Player)) victim.removeEffect(inst.getEffect());
            }
            if (victim.getType().is(MAGICAL)) {
                victim.invulnerableTime = 0;
                victim.hurt(victim.damageSources().mobAttack(caster), (float) (def.damage * def.param("magic_bonus", 0.5)));
            }
        }
        double ignite = def.param("ignite", 0);
        if (ignite > 0 && com.animegacha.util.AbilityTargeting.isEnemy(caster, victim)) victim.setSecondsOnFire((int) ignite);
    }
}
