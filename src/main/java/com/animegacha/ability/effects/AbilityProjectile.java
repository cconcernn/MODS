package com.animegacha.ability.effects;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.ability.AbilityExecutor;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.registry.ModEntities;
import com.animegacha.util.AbilityTargeting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

/**
 * One generic projectile for all ranged abilities (blood spears, fireballs, wind blades...). Pure particles visually,
 * no gravity, short lifetime, never breaks blocks.
 */
public class AbilityProjectile extends ThrowableProjectile {
    private static final EntityDataAccessor<String> DATA_PARTICLE = SynchedEntityData.defineId(AbilityProjectile.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(AbilityProjectile.class, EntityDataSerializers.INT);

    private ResourceLocation ability;
    private float damage;
    private float radius;
    private int lifetime = 60;
    private boolean magic;
    private boolean pierce;

    public AbilityProjectile(EntityType<? extends AbilityProjectile> type, Level level) {
        super(type, level);
    }

    public static AbilityProjectile create(Level level, LivingEntity owner, AbilityDefinition def, float damage, float radius) {
        AbilityProjectile p = new AbilityProjectile(ModEntities.ABILITY_PROJECTILE.get(), level);
        p.setOwner(owner);
        p.setPos(owner.getX(), owner.getEyeY() - 0.2, owner.getZ());
        p.ability = def.id;
        p.damage = damage;
        p.radius = radius;
        p.magic = def.isMagic();
        p.pierce = def.param("pierce", 0) > 0;
        p.lifetime = (int) def.param("lifetime", 60);
        p.entityData.set(DATA_PARTICLE, def.particle);
        p.entityData.set(DATA_COLOR, def.color);
        return p;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_PARTICLE, "dust");
        this.entityData.define(DATA_COLOR, 0xB28CFF);
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            ParticleOptions p = particle();
            Vec3 v = getDeltaMovement();
            for (int i = 0; i < 2; i++) {
                level().addParticle(p, getX() - v.x * i * 0.5, getY() - v.y * i * 0.5, getZ() - v.z * i * 0.5, 0, 0, 0);
            }
        } else if (tickCount > lifetime) {
            discard();
        }
    }

    private ParticleOptions particle() {
        String id = entityData.get(DATA_PARTICLE);
        int c = entityData.get(DATA_COLOR);
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F), 1.6F);
        if (id == null || id.isEmpty() || id.equals("dust")) return dust;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        ParticleType<?> type = rl == null ? null : ForgeRegistries.PARTICLE_TYPES.getValue(rl);
        return type instanceof SimpleParticleType s ? s : dust;
    }

    private DamageSource source() {
        Entity owner = getOwner();
        if (magic) return damageSources().indirectMagic(this, owner);
        if (owner instanceof Player pl) return damageSources().thrown(this, pl);
        return damageSources().thrown(this, owner);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return super.canHitEntity(target) && owner != null && AbilityTargeting.isEnemy(owner, target);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide) return;
        Entity owner = getOwner();
        if (hit.getEntity() instanceof LivingEntity victim && owner != null && AbilityTargeting.isEnemy(owner, victim)) {
            victim.invulnerableTime = 0;
            if (victim.hurt(source(), damage)) applyOnHit(victim);
        }
        if (radius > 0) impact(hit.getLocation());
        if (!pierce) discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level().isClientSide) return;
        if (radius > 0) impact(hit.getLocation());
        discard();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
    }

    private void applyOnHit(LivingEntity victim) {
        AbilityDefinition def = AGData.ABILITIES.get(ability);
        if (def != null && getOwner() instanceof LivingEntity le) AbilityExecutor.applyOnHitEffects(le, def, victim);
    }

    private void impact(Vec3 pos) {
        Entity owner = getOwner();
        if (owner == null || !(level() instanceof ServerLevel sl)) return;
        for (LivingEntity e : AbilityTargeting.enemiesAround(owner, pos, radius)) {
            e.invulnerableTime = 0;
            if (e.hurt(source(), damage * 0.6F)) applyOnHit(e);
        }
        int n = (int) Math.round(12 * AGConfig.PARTICLE_MULTIPLIER.get());
        if (n > 0) sl.sendParticles(particle(), pos.x, pos.y, pos.z, n, radius * 0.4, radius * 0.3, radius * 0.4, 0.05);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lifetime = 0; // stale projectile after reload: remove next tick
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    public void reflect(Entity newOwner) {
        setOwner(newOwner);
        setDeltaMovement(getDeltaMovement().scale(-1.0));
    }
}
