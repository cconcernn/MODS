package com.animegacha.event;

import com.animegacha.AnimeGacha;
import com.animegacha.ability.Stances;
import com.animegacha.ability.effects.AbilityProjectile;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.progression.CharacterLeveling;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.character.relationship.BondManager;
import com.animegacha.character.relationship.DialogueManager;
import com.animegacha.config.AGConfig;
import com.animegacha.gacha.currency.CurrencyManager;
import com.animegacha.player.attributes.DerivedStats;
import com.animegacha.player.level.ExpRewards;
import com.animegacha.player.level.LevelManager;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.AbilityTargeting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;

/** Combat hooks: kill rewards, crits, dodge, counter/reflect stances. Only reacts to events, never scans the world. */
@Mod.EventBusSubscriber(modid = AnimeGacha.MODID)
public final class CombatEvents {
    public static final TagKey<EntityType<?>> REFLECTABLE = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(AnimeGacha.MODID, "reflectable_projectiles"));

    private CombatEvents() {}

    // ------------------------------------------------------------------ kills

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || victim instanceof Player || victim instanceof CompanionEntity) return;
        Entity killer = event.getSource().getEntity();
        ServerPlayer player = null;
        CompanionEntity companion = null;
        // fake players (e.g. automated mob farms from other mods) never earn RPG rewards
        if (killer instanceof ServerPlayer sp && !(sp instanceof net.minecraftforge.common.util.FakePlayer)) player = sp;
        else if (killer instanceof CompanionEntity c && c.getOwnerUUID() != null && victim.getServer() != null) {
            player = victim.getServer().getPlayerList().getPlayer(c.getOwnerUUID());
            if (!c.isTemporary()) companion = c;
        }
        if (player == null) return;
        PlayerData d = AGCapabilities.get(player);
        long gameTime = player.level().getGameTime();
        double mult = ExpRewards.farmMultiplier(player.getUUID(), victim, gameTime);
        long exp = Math.round(ExpRewards.baseExp(victim) * mult);
        boolean boss = ExpRewards.isBoss(victim);
        if (exp > 0) LevelManager.addExp(player, exp);
        if (boss) {
            CurrencyManager.add(player, AGConfig.CRYSTALS_PER_BOSS.get(), "boss");
            d.addCounter("boss_kills", 1);
        } else if (victim instanceof Enemy && player.getRandom().nextDouble() < AGConfig.CRYSTAL_KILL_CHANCE.get() * mult) {
            long c = Math.max(1, Math.min(60, Math.round(2 * Math.pow(ExpRewards.difficulty(victim), 0.7))));
            if (ExpRewards.isElite(victim)) c += 10;
            CurrencyManager.add(player, c, "kill");
        }
        d.addCounter("kills", 1);
        QuestManager.onKill(player, victim);
        // shared progress for active companions nearby ("fighting together")
        for (ResourceLocation id : new ArrayList<>(d.active.keySet())) {
            CompanionEntity c = com.animegacha.party.PartyManager.findActive(player, id);
            if (c == null || c.level() != victim.level() || c.distanceToSqr(victim) > 32 * 32) continue;
            CharacterLeveling.addExp(player, id, Math.max(1, Math.round(exp * (c == companion ? 0.8 : 0.5))));
            if (player.getRandom().nextInt(3) == 0) BondManager.add(player, id, 1);
            if (c == companion) {
                CharacterProgress p = d.character(id);
                if (p != null) p.kills++;
                QuestManager.onCompanionKill(player, id, victim);
                c.triggerAnim(CompanionAnimations.ACTION, "victory");
                if (boss || player.getRandom().nextInt(6) == 0) DialogueManager.event(c, player, "victory", boss ? 0 : 400);
            }
        }
        d.markDirty();
    }

    // ------------------------------------------------------------------ damage modifiers

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource src = event.getSource();
        Entity attacker = src.getEntity();
        float amount = event.getAmount();
        if (attacker instanceof ServerPlayer sp && AGConfig.PLAYER_STATS_ENABLED.get() && !AbilityTargeting.sameSide(sp, victim)) {
            PlayerData d = AGCapabilities.get(sp);
            if (sp.getRandom().nextDouble() < DerivedStats.critChance(d)) {
                amount *= (float) DerivedStats.critDamage(d);
                ((ServerLevel) sp.level()).sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
            }
            if (src.getDirectEntity() instanceof AbstractArrow) amount *= (float) (1 + DerivedStats.rangedBonus(d));
            double low = PlayerAbilities.bonus(d, "low_health_damage");
            if (low > 0 && sp.getHealth() < sp.getMaxHealth() * 0.35F) amount *= (float) (1 + low);
            if (src.getDirectEntity() == sp) {
                double life = Math.min(0.3, PlayerAbilities.bonus(d, "lifesteal"));
                if (life > 0) sp.heal(amount * (float) life);
            }
        }
        if (attacker instanceof CompanionEntity c && c.getOwnerPlayer() instanceof ServerPlayer owner) {
            amount *= (float) (1 + PlayerAbilities.bonus(AGCapabilities.get(owner), "companion_damage"));
            if (owner.getLastHurtByMob() == victim && owner.getRandom().nextInt(5) == 0) BondManager.add(owner, c.getCharacterId(), 2); // protecting the owner
        }
        if (attacker != null && Stances.has(attacker, Stances.RAGE)) amount *= 1.25F;
        if (victim instanceof ServerPlayer vp && AGConfig.PLAYER_STATS_ENABLED.get()) {
            double red = Math.min(0.5, PlayerAbilities.bonus(AGCapabilities.get(vp), "damage_reduction"));
            if (red > 0) amount *= (float) (1 - red);
        }
        if (victim instanceof CompanionEntity vc && vc.getOwnerPlayer() instanceof ServerPlayer owner) {
            double red = Math.min(0.5, PlayerAbilities.bonus(AGCapabilities.get(owner), "companion_defense"));
            if (red > 0) amount *= (float) (1 - red);
        }
        if (Stances.has(victim, Stances.GUARD)) amount *= 0.7F;
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void attack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource src = event.getSource();
        Entity attacker = src.getEntity();
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        // counter stance
        if (attacker instanceof LivingEntity la && Stances.has(victim, Stances.COUNTER) && AbilityTargeting.isEnemy(victim, la)) {
            Stances.clear(victim, Stances.COUNTER);
            event.setCanceled(true);
            float dmg = (float) Stances.value(victim, Stances.COUNTER + "_damage", 6);
            DamageSource back = victim instanceof Player p ? victim.damageSources().playerAttack(p) : victim.damageSources().mobAttack(victim);
            la.invulnerableTime = 0;
            la.hurt(back, dmg);
            ((ServerLevel) victim.level()).sendParticles(ParticleTypes.SWEEP_ATTACK, la.getX(), la.getY() + 1, la.getZ(), 2, 0.2, 0.2, 0.2, 0);
            ((ServerLevel) victim.level()).sendParticles(ParticleTypes.POOF, victim.getX(), victim.getY() + 1, victim.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
            return;
        }
        // magic reflection / antimagic
        if (Stances.has(victim, Stances.REFLECT) && (src.is(DamageTypes.MAGIC) || src.is(DamageTypes.INDIRECT_MAGIC) || src.is(DamageTypeTags.WITCH_RESISTANT_TO))) {
            event.setCanceled(true);
            return;
        }
        // dodge (players, entity attacks only)
        if (victim instanceof ServerPlayer vp && attacker != null && AGConfig.PLAYER_STATS_ENABLED.get()) {
            double dodge = DerivedStats.dodge(AGCapabilities.get(vp));
            if (dodge > 0 && vp.getRandom().nextDouble() < dodge) {
                event.setCanceled(true);
                ((ServerLevel) vp.level()).sendParticles(ParticleTypes.CLOUD, vp.getX(), vp.getY() + 1, vp.getZ(), 5, 0.3, 0.4, 0.3, 0.02);
            }
        }
    }

    @SubscribeEvent
    public static void projectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        Entity target = hit.getEntity();
        Projectile proj = event.getProjectile();
        if (proj.level().isClientSide || !Stances.has(target, Stances.REFLECT)) return;
        boolean reflectable = proj instanceof AbilityProjectile || proj.getType().is(REFLECTABLE);
        if (!reflectable) return;
        if (proj instanceof AbilityProjectile ap) ap.reflect(target);
        else {
            proj.setOwner(target);
            proj.setDeltaMovement(proj.getDeltaMovement().scale(-1));
        }
        event.setCanceled(true);
        ((ServerLevel) proj.level()).sendParticles(ParticleTypes.ENCHANTED_HIT, proj.getX(), proj.getY(), proj.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
    }
}
