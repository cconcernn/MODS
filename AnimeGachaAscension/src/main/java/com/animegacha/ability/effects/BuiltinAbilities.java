package com.animegacha.ability.effects;

import com.animegacha.ability.*;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.transformation.TransformationManager;
import com.animegacha.config.AGConfig;
import com.animegacha.party.PartyManager;
import com.animegacha.util.JsonUtil;
import com.animegacha.util.SafeTeleport;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Built-in, reusable ability behaviours. Every character ability is a JSON file selecting one of these types
 * and tuning its numbers; no per-character Java code exists.
 */
public final class BuiltinAbilities {
    private BuiltinAbilities() {}

    public static void register(BiConsumer<String, AbilityType> r) {
        r.accept("melee_burst", new MeleeBurst());
        r.accept("spin", new Spin());
        r.accept("dash_strike", new DashStrike());
        r.accept("blink", new Blink());
        r.accept("projectile", new Projectile());
        r.accept("area_burst", new AreaBurst());
        r.accept("self_buff", new SelfBuff());
        r.accept("heal", new Heal());
        r.accept("apply_effect", new ApplyEffect());
        r.accept("transform", new Transform());
        r.accept("clone", new Summon(true));
        r.accept("summon", new Summon(false));
        r.accept("counter", new StanceAbility(Stances.COUNTER));
        r.accept("reflect", new StanceAbility(Stances.REFLECT));
        r.accept("shield", new Shield());
        r.accept("taunt", new Taunt());
        r.accept("rally", new Rally());
        r.accept("combo", new Combo());
        r.accept("passive", new AbilityType() {
            @Override
            public boolean execute(AbilityContext ctx) {
                return false;
            }

            @Override
            public boolean aiShouldUse(AbilityContext ctx) {
                return false;
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    static Vec3 front(AbilityContext ctx, double dist) {
        return ctx.caster.position().add(0, ctx.caster.getBbHeight() * 0.5, 0).add(ctx.look().scale(dist));
    }

    static boolean inFront(LivingEntity caster, Vec3 dir, LivingEntity e, double minDot) {
        Vec3 to = e.position().subtract(caster.position());
        if (to.lengthSqr() < 1.0) return true;
        return to.normalize().dot(dir) >= minDot;
    }

    /** Point the caster aims at (players: raycast; mobs: target). */
    static Vec3 aimPoint(AbilityContext ctx, double range) {
        if (ctx.target != null && ctx.caster.distanceTo(ctx.target) <= range + 2) return ctx.target.position();
        Vec3 eye = ctx.caster.getEyePosition();
        Vec3 end = eye.add(ctx.caster.getLookAngle().scale(range));
        HitResult hit = ctx.level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ctx.caster));
        Vec3 p = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        // nearest enemy close to the aim line gets snapped (helps players hit moving targets)
        List<LivingEntity> near = ctx.enemiesAround(p, 2.5);
        return near.isEmpty() ? p : near.get(0).position();
    }

    static void applyEffects(AbilityContext ctx, LivingEntity e, JsonObject params, int duration) {
        for (JsonElement el : JsonUtil.arr(params, "effects")) {
            JsonObject o = el.getAsJsonObject();
            ResourceLocation id = JsonUtil.rl(o, "effect", "minecraft");
            MobEffect eff = id == null ? null : ForgeRegistries.MOB_EFFECTS.getValue(id);
            if (eff == null) continue;
            int dur = JsonUtil.integer(o, "duration", duration);
            int amp = JsonUtil.integer(o, "amplifier", 0);
            if (e instanceof Player && !eff.isBeneficial()) {
                // never hard-lock players: cap harmful durations
                dur = Math.min(dur, AGConfig.GENJUTSU_MAX_PLAYER_TICKS.get());
                if (eff == com.animegacha.registry.ModEffects.GENJUTSU.get()) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 0), ctx.caster);
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, Math.min(dur, 40), 0), ctx.caster);
                    continue;
                }
                amp = Math.min(amp, 1);
            }
            if (dur > 0) e.addEffect(new MobEffectInstance(eff, dur, amp), ctx.caster);
        }
    }

    static void moveCaster(AbilityContext ctx, Vec3 to) {
        if (ctx.caster instanceof ServerPlayer sp) {
            sp.teleportTo(to.x, to.y, to.z);
            sp.resetFallDistance();
        } else {
            ctx.caster.moveTo(to.x, to.y, to.z, ctx.caster.getYRot(), ctx.caster.getXRot());
            if (ctx.caster instanceof Mob m) m.getNavigation().stop();
        }
        ctx.caster.fallDistance = 0;
    }

    /** Farthest collision-free position along a direction, keeping caster's height (no clipping through walls). */
    static Vec3 freePath(AbilityContext ctx, Vec3 dir, double dist) {
        Vec3 start = ctx.caster.position();
        Vec3 best = start;
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        if (flat.lengthSqr() < 1e-4) return start;
        flat = flat.normalize();
        for (double d = 0.5; d <= dist; d += 0.5) {
            Vec3 c = start.add(flat.scale(d));
            AABB bb = ctx.caster.getBoundingBox().move(c.subtract(start));
            if (!ctx.level.noCollision(ctx.caster, bb)) {
                AABB up = bb.move(0, 1, 0);
                if (ctx.level.noCollision(ctx.caster, up)) {
                    start = start.add(0, 1, 0);
                    best = c.add(0, 1, 0);
                    continue;
                }
                break;
            }
            best = c;
        }
        return best;
    }

    // ------------------------------------------------------------------ types

    /** Rapid series of hits in front of the caster (chainsaw flurry, sword combos). */
    static final class MeleeBurst implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            int hits = Math.max(1, ctx.def.count);
            int interval = (int) ctx.def.param("interval", 4);
            for (int i = 0; i < hits; i++) {
                Scheduler.schedule(i * interval + 1, () -> {
                    if (!ctx.caster.isAlive()) return;
                    Vec3 dir = ctx.look();
                    Vec3 center = ctx.caster.position().add(dir.scale(ctx.def.range * 0.5));
                    for (LivingEntity e : ctx.enemiesAround(center, ctx.def.range * 0.6 + 0.8)) {
                        if (inFront(ctx.caster, dir, e, 0.2)) ctx.hurt(e, ctx.damage(), null);
                    }
                    ctx.caster.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                    ctx.spawnParticles(center.add(0, 1, 0), 6, 0.5);
                    ctx.level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y + 1, center.z, 1, 0, 0, 0, 0);
                });
            }
            ctx.playSound();
            return true;
        }
    }

    /** Whirlwind around the caster with knockback. */
    static final class Spin implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            int spins = Math.max(1, ctx.def.count);
            int interval = (int) ctx.def.param("interval", 6);
            double kb = ctx.def.param("knockback", 0.6);
            for (int i = 0; i < spins; i++) {
                Scheduler.schedule(i * interval + 1, () -> {
                    if (!ctx.caster.isAlive()) return;
                    Vec3 c = ctx.caster.position();
                    for (LivingEntity e : ctx.enemiesAround(c, ctx.def.radius)) {
                        if (ctx.hurt(e, ctx.damage(), null) && kb > 0) {
                            Vec3 push = e.position().subtract(c).normalize().scale(kb);
                            e.push(push.x, 0.15, push.z);
                            e.hurtMarked = true;
                        }
                    }
                    for (int a = 0; a < 8; a++) {
                        double ang = a * Math.PI / 4;
                        Vec3 p = c.add(Math.cos(ang) * ctx.def.radius * 0.8, 1.0, Math.sin(ang) * ctx.def.radius * 0.8);
                        ctx.level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                    ctx.spawnParticles(c.add(0, 1, 0), 10, ctx.def.radius * 0.4);
                });
            }
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.target != null && ctx.caster.distanceTo(ctx.target) <= ctx.def.radius + 0.5;
        }
    }

    /** Dash forward (or to the target) hitting everything on the path, e.g. Raikiri. */
    static final class DashStrike implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            Vec3 start = ctx.caster.position();
            Vec3 dir = ctx.look();
            double dist = ctx.def.range;
            if (ctx.target != null && ctx.player == null) dist = Math.min(dist, ctx.caster.distanceTo(ctx.target) + 0.5);
            Vec3 end = freePath(ctx, dir, dist);
            AABB sweep = new AABB(start, end).inflate(1.3, 1.0, 1.3).expandTowards(0, ctx.caster.getBbHeight(), 0);
            List<LivingEntity> hit = ctx.level.getEntitiesOfClass(LivingEntity.class, sweep,
                    e -> e != ctx.caster && com.animegacha.util.AbilityTargeting.isEnemy(ctx.caster, e));
            Vec3 seg = end.subtract(start);
            int steps = Math.max(1, (int) (seg.length() * 2));
            for (int i = 0; i <= steps; i++) {
                Vec3 p = start.add(seg.scale(i / (double) steps)).add(0, 1, 0);
                ctx.spawnParticles(p, 2, 0.2);
            }
            moveCaster(ctx, end);
            for (LivingEntity e : hit) {
                ctx.hurt(e, ctx.damage(), null);
                double kb = ctx.def.param("knockback", 0.4);
                if (kb > 0) {
                    e.push(dir.x * kb, 0.2, dir.z * kb);
                    e.hurtMarked = true;
                }
            }
            if (ctx.def.param("jump", 0) > 0) {
                ctx.caster.setDeltaMovement(ctx.caster.getDeltaMovement().add(0, ctx.def.param("jump", 0), 0));
                ctx.caster.hurtMarked = true;
            }
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            if (ctx.target == null) return false;
            double d = ctx.caster.distanceTo(ctx.target);
            return d >= 2.5 && d <= ctx.def.range + 1;
        }
    }

    /** Short teleport, behind the target if there is one. */
    static final class Blink implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            Vec3 dest;
            if (ctx.target != null && ctx.caster.distanceTo(ctx.target) <= ctx.def.range + 2) {
                Vec3 behind = ctx.target.position().add(ctx.target.getLookAngle().multiply(1, 0, 1).normalize().scale(-1.5));
                dest = behind;
                if (ctx.caster instanceof PathfinderMob pm && !SafeTeleport.isSafe(pm, BlockPos.containing(behind))) dest = ctx.target.position().add(ctx.look().scale(-1.2));
            } else {
                dest = freePath(ctx, ctx.caster.getLookAngle(), ctx.def.range);
            }
            if (ctx.caster instanceof PathfinderMob pm && !SafeTeleport.isSafe(pm, BlockPos.containing(dest))) {
                Vec3 alt = SafeTeleport.findAlong(pm, ctx.caster.position(), ctx.look(), ctx.def.range);
                if (alt == null) return false;
                dest = alt;
            } else if (ctx.player != null) {
                BlockPos bp = BlockPos.containing(dest);
                AABB bb = ctx.player.getBoundingBox().move(dest.subtract(ctx.player.position()));
                if (!ctx.level.noCollision(ctx.player, bb) || !ctx.level.isLoaded(bp)) dest = freePath(ctx, ctx.caster.getLookAngle(), ctx.def.range);
            }
            ctx.level.sendParticles(ParticleTypes.LARGE_SMOKE, ctx.caster.getX(), ctx.caster.getY() + 1, ctx.caster.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
            moveCaster(ctx, dest);
            if (ctx.target != null) ctx.caster.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, ctx.target.getEyePosition());
            ctx.spawnParticles(dest.add(0, 1, 0), 12, 0.4);
            if (ctx.def.damage > 0) {
                for (LivingEntity e : ctx.enemiesAround(dest, Math.max(1.8, ctx.def.radius))) ctx.hurt(e, ctx.damage(), null);
            }
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.target != null && ctx.caster.distanceTo(ctx.target) > 3 && ctx.caster.distanceTo(ctx.target) < ctx.def.range + 2;
        }
    }

    /** One or several projectiles (blood spears, fire ball, wind blades). */
    static final class Projectile implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            int n = Math.max(1, ctx.def.count);
            double spread = ctx.def.param("spread", 8);
            Vec3 aim;
            if (ctx.target != null && ctx.player == null) {
                aim = ctx.target.getEyePosition().subtract(ctx.caster.getEyePosition()).normalize();
            } else {
                aim = ctx.caster.getLookAngle();
            }
            double baseYaw = Math.atan2(aim.z, aim.x);
            double pitch = Math.asin(Math.max(-1, Math.min(1, aim.y)));
            for (int i = 0; i < n; i++) {
                double off = n == 1 ? 0 : Math.toRadians(spread) * (i - (n - 1) / 2.0);
                double yaw = baseYaw + off;
                Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
                AbilityProjectile p = AbilityProjectile.create(ctx.level, ctx.caster, ctx.def, (float) ctx.damage(), (float) ctx.def.radius);
                p.shoot(dir.x, dir.y, dir.z, (float) ctx.def.speed, 0.5F);
                ctx.level.addFreshEntity(p);
            }
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.target != null && ctx.caster.hasLineOfSight(ctx.target) && ctx.caster.distanceTo(ctx.target) <= ctx.def.range;
        }
    }

    /** Area burst at the target / aim point: hammer smash, explosion visual, space distortion, frost nova. */
    static final class AreaBurst implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            boolean self = ctx.def.param("self_centered", 0) > 0;
            Vec3 c = self ? ctx.caster.position() : aimPoint(ctx, ctx.def.range);
            int waves = Math.max(1, ctx.def.count);
            int interval = (int) ctx.def.param("interval", 8);
            double pull = ctx.def.param("pull", 0);
            double launch = ctx.def.param("launch", 0);
            boolean explosion = ctx.def.param("explosion_visual", 0) > 0;
            for (int w = 0; w < waves; w++) {
                Scheduler.schedule(w * interval + (int) ctx.def.param("delay", 1), () -> {
                    if (!ctx.caster.isAlive()) return;
                    for (LivingEntity e : ctx.enemiesAround(c, ctx.def.radius)) {
                        if (ctx.hurt(e, ctx.damage(), null)) {
                            applyEffects(ctx, e, ctx.def.params, ctx.duration());
                            Vec3 v = c.subtract(e.position());
                            if (pull != 0 && v.lengthSqr() > 0.1) e.push(v.normalize().x * pull, 0, v.normalize().z * pull);
                            if (launch > 0) e.push(0, launch, 0);
                            e.hurtMarked = true;
                        }
                    }
                    ctx.spawnParticles(c.add(0, 0.5, 0), 25, ctx.def.radius * 0.45);
                    if (explosion) {
                        ctx.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
                        ctx.level.playSound(null, c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.1F);
                        if (AGConfig.BLOCK_DESTRUCTION.get() && ctx.def.param("block_power", 0) > 0) {
                            ctx.level.explode(ctx.caster, c.x, c.y, c.z, (float) ctx.def.param("block_power", 0), Level.ExplosionInteraction.MOB);
                        }
                    }
                });
            }
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            if (ctx.target == null) return false;
            if (ctx.def.param("self_centered", 0) > 0) return ctx.caster.distanceTo(ctx.target) <= ctx.def.radius;
            return ctx.caster.distanceTo(ctx.target) <= ctx.def.range + 1;
        }
    }

    /** Temporary self buff using vanilla effects (+ optional heal and stance). */
    static final class SelfBuff implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            applyEffects(ctx, ctx.caster, ctx.def.params, ctx.duration());
            double heal = ctx.def.param("heal", 0);
            if (heal > 0) ctx.caster.heal((float) heal);
            String stance = ctx.def.paramStr("stance", "");
            if (!stance.isEmpty()) Stances.set(ctx.caster, stance, ctx.duration());
            ctx.spawnParticles(ctx.caster.position().add(0, 1, 0), 30, 0.6);
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.target != null && ctx.caster.distanceTo(ctx.target) < 8;
        }
    }

    static final class Heal implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            float amount = (float) Math.max(1, ctx.damage());
            ctx.caster.heal(amount);
            if (ctx.def.affectsAllies) {
                for (LivingEntity e : ctx.alliesAround(ctx.caster.position(), ctx.def.radius)) {
                    e.heal(amount);
                    ctx.level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(), 2, 0.2, 0.1, 0.2, 0);
                }
            }
            ctx.spawnParticles(ctx.caster.position().add(0, 1, 0), 15, 0.6);
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            if (ctx.caster.getHealth() < ctx.caster.getMaxHealth() * 0.5F) return true;
            if (ctx.companion != null && ctx.def.affectsAllies) {
                Player owner = ctx.companion.getOwnerPlayer();
                return owner != null && owner.getHealth() < owner.getMaxHealth() * 0.5F && owner.distanceTo(ctx.caster) < ctx.def.radius;
            }
            return false;
        }
    }

    /** Status effect on the target (genjutsu, amaterasu...), optional damage and AoE. */
    static final class ApplyEffect implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            List<LivingEntity> victims;
            if (ctx.def.param("aoe", 0) > 0) {
                victims = ctx.enemiesAround(aimPoint(ctx, ctx.def.range), ctx.def.radius);
            } else {
                LivingEntity t = ctx.target;
                if (t == null || ctx.caster.distanceTo(t) > ctx.def.range + 2) {
                    List<LivingEntity> near = ctx.enemiesAround(aimPoint(ctx, ctx.def.range), 2.5);
                    t = near.isEmpty() ? null : near.get(0);
                }
                victims = t == null ? List.of() : List.of(t);
            }
            if (victims.isEmpty()) return false;
            for (LivingEntity v : victims) {
                if (ctx.def.damage > 0) ctx.hurt(v, ctx.damage(), null);
                if (com.animegacha.util.AbilityTargeting.isEnemy(ctx.caster, v)) applyEffects(ctx, v, ctx.def.params, ctx.duration());
                ctx.spawnParticles(v.position().add(0, v.getBbHeight() * 0.6, 0), 15, 0.4);
            }
            ctx.playSound();
            return true;
        }
    }

    /** Companions: switch to a form. Players: an inherited partial transformation buff. */
    static final class Transform implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            if (ctx.companion != null) {
                return TransformationManager.transform(ctx.companion, ctx.def.paramStr("form", "base"));
            }
            applyEffects(ctx, ctx.caster, ctx.def.params, ctx.duration());
            String stance = ctx.def.paramStr("stance", "");
            if (!stance.isEmpty()) Stances.set(ctx.caster, stance, ctx.duration());
            ctx.spawnParticles(ctx.caster.position().add(0, 1, 0), 40, 0.7);
            ctx.level.sendParticles(ParticleTypes.FLASH, ctx.caster.getX(), ctx.caster.getY() + 1, ctx.caster.getZ(), 1, 0, 0, 0, 0);
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.companion != null && ctx.target != null && TransformationManager.canTransform(ctx.companion, ctx.def.paramStr("form", "base"));
        }
    }

    /** Shadow clones (copies of the caster character) or summoned helper characters. Hard-capped per owner. */
    static final class Summon implements AbilityType {
        private final boolean clone;

        Summon(boolean clone) {
            this.clone = clone;
        }

        @Override
        public boolean execute(AbilityContext ctx) {
            UUID owner = ctx.player != null ? ctx.player.getUUID() : ctx.companion != null ? ctx.companion.getOwnerUUID() : null;
            if (owner == null) return false;
            ResourceLocation ch = JsonUtil.rl(ctx.def.params, "character", "animegacha");
            if (ch == null && clone && ctx.companion != null) ch = ctx.companion.getCharacterId();
            if (ch == null) return false;
            int level = ctx.companion != null ? ctx.companion.getCompanionLevel() : Math.max(1, AGCapabilities.get(ctx.player).level / 2);
            int awak = ctx.companion != null ? ctx.companion.getAwakening() : 0;
            int n = PartyManager.spawnTemporaries(ctx.caster, owner, ch, ctx.def.count, Math.max(60, ctx.duration()), level, awak);
            if (n > 0) ctx.playSound();
            return n > 0;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.target != null && ctx.companion != null && PartyManager.countTemporaries(ctx.caster, ctx.companion.getOwnerUUID()) < AGConfig.MAX_CLONES_PER_OWNER.get();
        }
    }

    /** Counter stance or magic reflection stance. */
    static final class StanceAbility implements AbilityType {
        private final String stance;

        StanceAbility(String stance) {
            this.stance = stance;
        }

        @Override
        public boolean execute(AbilityContext ctx) {
            Stances.set(ctx.caster, stance, Math.max(20, ctx.duration()));
            Stances.setValue(ctx.caster, stance + "_damage", ctx.damage());
            ctx.spawnParticles(ctx.caster.position().add(0, 1, 0), 20, 0.6);
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.target != null && ctx.caster.distanceTo(ctx.target) < 6 && ctx.caster.getHealth() < ctx.caster.getMaxHealth() * 0.85F;
        }
    }

    /** Absorption shield on self (and allies if affects_allies). */
    static final class Shield implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            int amp = Math.max(0, (int) Math.round(ctx.damage() / 4.0) - 1);
            int dur = Math.max(40, ctx.duration());
            ctx.caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, Math.min(amp, 4)));
            if (ctx.def.affectsAllies) {
                for (LivingEntity e : ctx.alliesAround(ctx.caster.position(), ctx.def.radius)) {
                    if (e != ctx.caster) e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, Math.min(amp, 3)));
                }
            }
            String stance = ctx.def.paramStr("stance", "");
            if (!stance.isEmpty()) Stances.set(ctx.caster, stance, dur);
            ctx.spawnParticles(ctx.caster.position().add(0, 1, 0), 25, 0.7);
            ctx.playSound();
            return true;
        }
    }

    /** Pull aggro of nearby monsters to the caster, gaining a guard stance. */
    static final class Taunt implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            int n = 0;
            for (LivingEntity e : ctx.enemiesAround(ctx.caster.position(), ctx.def.radius)) {
                if (e instanceof Mob m && !(e instanceof Player)) {
                    m.setTarget(ctx.caster);
                    n++;
                }
            }
            Stances.set(ctx.caster, Stances.GUARD, Math.max(40, ctx.duration()));
            ctx.spawnParticles(ctx.caster.position().add(0, 1, 0), 20, ctx.def.radius * 0.3);
            ctx.playSound();
            return n >= 0;
        }
    }

    /** Buffs the whole team (owner, companions, pets) nearby. */
    static final class Rally implements AbilityType {
        @Override
        public boolean execute(AbilityContext ctx) {
            for (LivingEntity e : ctx.alliesAround(ctx.caster.position(), ctx.def.radius)) {
                applyEffects(ctx, e, ctx.def.params, ctx.duration());
                ctx.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + e.getBbHeight(), e.getZ(), 3, 0.2, 0.2, 0.2, 0);
            }
            ctx.spawnParticles(ctx.caster.position().add(0, 1, 0), 20, ctx.def.radius * 0.3);
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            return ctx.target != null;
        }
    }

    /** Joint technique: needs the partner character (same owner) close by. */
    static final class Combo implements AbilityType {
        static CompanionEntity partner(AbilityContext ctx) {
            if (ctx.companion == null) return null;
            ResourceLocation pid = JsonUtil.rl(ctx.def.params, "partner", "animegacha");
            if (pid == null) return null;
            List<CompanionEntity> l = ctx.level.getEntitiesOfClass(CompanionEntity.class, ctx.caster.getBoundingBox().inflate(10),
                    c -> pid.equals(c.getCharacterId()) && !c.isTemporary() && c.getOwnerUUID() != null && c.getOwnerUUID().equals(ctx.companion.getOwnerUUID()));
            return l.isEmpty() ? null : l.get(0);
        }

        @Override
        public boolean execute(AbilityContext ctx) {
            CompanionEntity partner = partner(ctx);
            if (partner == null || ctx.target == null) return false;
            int bondReq = (int) ctx.def.param("bond", 0);
            if (ctx.companion.getBond() < bondReq || partner.getBond() < bondReq) return false;
            partner.triggerAnim(CompanionAnimations.ACTION, "ability");
            Vec3 c = ctx.target.position();
            for (int w = 0; w < Math.max(1, ctx.def.count); w++) {
                Scheduler.schedule(1 + w * 6, () -> {
                    for (LivingEntity e : ctx.enemiesAround(c, ctx.def.radius)) {
                        ctx.hurt(e, ctx.damage(), null);
                        e.push(0, 0.3, 0);
                        e.hurtMarked = true;
                    }
                    ctx.spawnParticles(c.add(0, 1, 0), 30, ctx.def.radius * 0.4);
                    ctx.level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y + 1, c.z, 4, 1, 0.5, 1, 0);
                });
            }
            if (ctx.companion.getOwnerPlayer() instanceof ServerPlayer sp) {
                com.animegacha.character.relationship.DialogueManager.event(ctx.companion, sp, "combo", 0);
            }
            ctx.playSound();
            return true;
        }

        @Override
        public boolean aiShouldUse(AbilityContext ctx) {
            if (ctx.target == null || ctx.caster.distanceTo(ctx.target) > ctx.def.range) return false;
            CompanionEntity p = partner(ctx);
            int bondReq = (int) ctx.def.param("bond", 0);
            return p != null && ctx.companion.getBond() >= bondReq && p.getBond() >= bondReq;
        }
    }
}
