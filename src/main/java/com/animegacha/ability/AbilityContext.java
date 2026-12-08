package com.animegacha.ability;

import com.animegacha.character.CompanionEntity;
import com.animegacha.config.AGConfig;
import com.animegacha.util.AbilityTargeting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;

/** Everything an ability effect needs: caster, target, damage scaling and safe helper methods. */
public final class AbilityContext {
    public final ServerLevel level;
    public final LivingEntity caster;
    @Nullable public final ServerPlayer player;      // the player casting (null for companions)
    @Nullable public final CompanionEntity companion; // the companion casting (null for players)
    @Nullable public final LivingEntity target;
    public final AbilityDefinition def;
    public final double damageScale;
    public final double durationScale;

    public AbilityContext(ServerLevel level, LivingEntity caster, @Nullable ServerPlayer player, @Nullable CompanionEntity companion,
                          @Nullable LivingEntity target, AbilityDefinition def, double damageScale, double durationScale) {
        this.level = level;
        this.caster = caster;
        this.player = player;
        this.companion = companion;
        this.target = target;
        this.def = def;
        this.damageScale = damageScale;
        this.durationScale = durationScale;
    }

    public double damage() {
        return def.damage * damageScale * AGConfig.ABILITY_DAMAGE_MULTIPLIER.get();
    }

    public int duration() {
        return (int) Math.round(def.duration * durationScale);
    }

    public DamageSource damageSource(@Nullable Entity direct) {
        if (player != null) {
            return def.isMagic() ? level.damageSources().indirectMagic(direct != null ? direct : player, player) : level.damageSources().playerAttack(player);
        }
        return def.isMagic() ? level.damageSources().indirectMagic(direct != null ? direct : caster, caster) : level.damageSources().mobAttack(caster);
    }

    /** Damage an entity if it is a valid enemy. Returns whether damage was applied. */
    public boolean hurt(LivingEntity victim, double amount, @Nullable Entity direct) {
        if (!AbilityTargeting.isEnemy(caster, victim)) return false;
        if (def.isMagic() && Stances.has(victim, Stances.REFLECT)) {
            spawnParticles(victim.position().add(0, 1, 0), "minecraft:enchanted_hit", 10, 0.3);
            return false;
        }
        int before = victim.invulnerableTime;
        victim.invulnerableTime = 0; // multi-hit abilities should not be eaten by i-frames
        boolean r = victim.hurt(damageSource(direct), (float) amount);
        if (!r) victim.invulnerableTime = before;
        if (r) AbilityExecutor.onAbilityHit(this, victim, amount);
        return r;
    }

    public List<LivingEntity> enemiesAround(Vec3 center, double radius) {
        return AbilityTargeting.enemiesAround(caster, center, radius);
    }

    public List<LivingEntity> alliesAround(Vec3 center, double radius) {
        return AbilityTargeting.alliesAround(caster, center, radius);
    }

    public Vec3 look() {
        if (target != null && player == null) return target.position().subtract(caster.position()).normalize();
        return caster.getLookAngle();
    }

    public void playSound() {
        if (def.sound == null) return;
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(def.sound);
        if (s != null) level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), s, SoundSource.PLAYERS, 1.0F, 0.9F + caster.getRandom().nextFloat() * 0.2F);
    }

    public ParticleOptions particle(String id) {
        if (id == null || id.isEmpty() || id.equals("dust")) {
            int c = def.color;
            return new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F), 1.4F);
        }
        ResourceLocation rl = ResourceLocation.tryParse(id);
        ParticleType<?> type = rl == null ? null : ForgeRegistries.PARTICLE_TYPES.getValue(rl);
        if (type instanceof SimpleParticleType simple) return simple;
        int c = def.color;
        return new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F), 1.4F);
    }

    public void spawnParticles(Vec3 pos, String particle, int count, double spread) {
        int n = (int) Math.round(count * AGConfig.PARTICLE_MULTIPLIER.get());
        if (n <= 0) return;
        level.sendParticles(particle(particle), pos.x, pos.y, pos.z, Math.min(n, 200), spread, spread, spread, 0.02);
    }

    public void spawnParticles(Vec3 pos, int count, double spread) {
        spawnParticles(pos, def.particle, count, spread);
        if (!def.particle.equals("dust")) spawnParticles(pos, "dust", count / 2, spread);
    }
}
