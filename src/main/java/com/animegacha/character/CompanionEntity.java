package com.animegacha.character;

import com.animegacha.character.ai.*;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.CharacterStats;
import com.animegacha.character.data.FormDefinition;
import com.animegacha.character.relationship.BondManager;
import com.animegacha.character.relationship.DialogueManager;
import com.animegacha.character.transformation.TransformationManager;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.party.CompanionWorldData;
import com.animegacha.party.PartyManager;
import com.animegacha.util.AbilityTargeting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.*;

/**
 * The single, generic living NPC used for every character. Everything character-specific (model, texture,
 * animations, stats, abilities, forms, dialogue) is resolved from {@link CharacterDefinition} data.
 * Progress is owned by the player's data; the entity is only a temporary physical representation.
 */
public class CompanionEntity extends PathfinderMob implements GeoEntity, OwnableEntity {
    private static final EntityDataAccessor<String> DATA_CHARACTER = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_FORM = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_COSTUME = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LEVEL = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BYTE);

    public static final int FLAG_TEMPORARY = 1;
    public static final int FLAG_SITTING = 2;
    public static final int FLAG_DISPLAY = 4;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    // server state
    private UUID token;
    private int awakening;
    private int bond;
    // owner's rank and the character's stage (server side; drive rank seal / ability unlocks)
    private com.animegacha.player.rank.Rank ownerRank = com.animegacha.player.rank.Rank.SSS;
    private int stage;
    private int lifetime = -1;
    private int formTicks;
    private final Map<String, Long> formCooldowns = new HashMap<>();
    public final Map<ResourceLocation, Long> abilityCooldowns = new HashMap<>();
    public long nextAbilityTick;
    private BlockPos home;
    private boolean validated;
    private long lastLineTick = -1000;
    // jobs given from chat (see CompanionWorkGoal); carried items are saved, the job itself is not
    private final net.minecraft.world.SimpleContainer carry = new net.minecraft.world.SimpleContainer(18);
    private WorkTask work = WorkTask.NONE;
    private WorkTask lastJob = WorkTask.NONE;
    private boolean blockedReported;
    public int workTicks;
    public int workDone;
    private int ownerCheckTimer;
    // client-only smoothed head look (degrees, relative to body); see CompanionModel#setCustomAnimations
    public float lookYaw, lookPitch;
    public double lookTime = -1;

    public CompanionEntity(EntityType<? extends CompanionEntity> type, Level level) {
        super(type, level);
        this.setPathfindingMalus(BlockPathTypes.LAVA, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 16.0F);
        this.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.DANGER_POWDER_SNOW, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.POWDER_SNOW, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
        for (EquipmentSlot slot : EquipmentSlot.values()) this.setDropChance(slot, 0.0F);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CHARACTER, "");
        this.entityData.define(DATA_FORM, "base");
        this.entityData.define(DATA_COSTUME, "default");
        this.entityData.define(DATA_OWNER, Optional.empty());
        this.entityData.define(DATA_MODE, 0);
        this.entityData.define(DATA_LEVEL, 1);
        this.entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new CompanionStayGoal(this));
        this.goalSelector.addGoal(2, new CompanionAbilityGoal(this));
        this.goalSelector.addGoal(3, new CompanionMeleeGoal(this, 1.25, true));
        this.goalSelector.addGoal(4, new CompanionWorkGoal(this));
        this.goalSelector.addGoal(5, new CompanionFollowOwnerGoal(this, 1.15, 6.0F, 2.5F));
        this.goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, 1.0));
        this.goalSelector.addGoal(7, new CompanionWanderGoal(this, 0.8));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new CompanionOwnerTargetGoal(this, true));
        this.targetSelector.addGoal(2, new CompanionOwnerTargetGoal(this, false));
        this.targetSelector.addGoal(3, new CompanionHurtByTargetGoal(this));
        this.targetSelector.addGoal(4, new CompanionAggressiveTargetGoal(this));
    }

    // ------------------------------------------------------------------ accessors

    public ResourceLocation getCharacterId() {
        return ResourceLocation.tryParse(this.entityData.get(DATA_CHARACTER));
    }

    @Nullable
    public CharacterDefinition definition() {
        return AGData.CHARACTERS.get(getCharacterId());
    }

    public void setCharacter(ResourceLocation id) {
        this.entityData.set(DATA_CHARACTER, id.toString());
    }

    public String getForm() {
        return this.entityData.get(DATA_FORM);
    }

    public void setFormData(String form) {
        this.entityData.set(DATA_FORM, form);
    }

    public String getCostume() {
        return this.entityData.get(DATA_COSTUME);
    }

    public void setCostume(String c) {
        this.entityData.set(DATA_COSTUME, c);
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(DATA_OWNER, Optional.ofNullable(uuid));
    }

    @Nullable
    public Player getOwnerPlayer() {
        UUID u = getOwnerUUID();
        return u == null ? null : this.level().getPlayerByUUID(u);
    }

    public CompanionMode getMode() {
        return CompanionMode.byId(this.entityData.get(DATA_MODE));
    }

    public void setMode(CompanionMode mode) {
        this.entityData.set(DATA_MODE, mode.ordinal());
        setFlag(FLAG_SITTING, mode == CompanionMode.WAIT);
        if (!mode.follows() && work != WorkTask.NONE) {
            work = WorkTask.NONE; // told to wait/wander: the job ends, carried items stay in the bag
            lastJob = WorkTask.NONE;
        }
        if (mode == CompanionMode.WAIT || mode == CompanionMode.WANDER) {
            this.home = this.blockPosition();
            this.restrictTo(home, mode == CompanionMode.WANDER ? 12 : 2);
            this.getNavigation().stop();
            if (mode == CompanionMode.WAIT) this.setTarget(null);
        } else {
            this.clearRestriction();
        }
        if (mode == CompanionMode.PASSIVE) this.setTarget(null);
    }

    public int getCompanionLevel() {
        return this.entityData.get(DATA_LEVEL);
    }

    public int getAwakening() {
        return awakening;
    }

    public int getBond() {
        return bond;
    }

    public boolean hasFlag(int flag) {
        return (this.entityData.get(DATA_FLAGS) & flag) != 0;
    }

    public void setFlag(int flag, boolean on) {
        byte b = this.entityData.get(DATA_FLAGS);
        this.entityData.set(DATA_FLAGS, (byte) (on ? (b | flag) : (b & ~flag)));
    }

    public boolean isTemporary() {
        return hasFlag(FLAG_TEMPORARY);
    }

    public boolean isDisplayOnly() {
        return hasFlag(FLAG_DISPLAY);
    }

    public UUID getToken() {
        return token;
    }

    public void setToken(UUID token) {
        this.token = token;
        this.validated = true;
    }

    public void makeTemporary(int lifetimeTicks) {
        setFlag(FLAG_TEMPORARY, true);
        this.lifetime = lifetimeTicks;
        this.validated = true;
    }

    public FormDefinition currentForm() {
        CharacterDefinition def = definition();
        return def == null ? null : def.form(getForm());
    }

    public int getFormTicks() {
        return formTicks;
    }

    public void setFormTicks(int t) {
        formTicks = t;
    }

    public Map<String, Long> formCooldowns() {
        return formCooldowns;
    }

    // ------------------------------------------------------------------ jobs (chat brain)

    public WorkTask getWork() {
        return work;
    }

    public boolean isWorking() {
        return work != WorkTask.NONE;
    }

    /** Starts a job; the caller has already put the companion into a following mode. */
    public void startWork(WorkTask task) {
        this.work = task;
        this.workTicks = 0;
        this.workDone = 0;
        this.blockedReported = false;
        if (task.gathers()) this.lastJob = task;
        this.getNavigation().stop();
    }

    /** Ends the current job: the companion comes back and hands over what it carries. */
    public void finishWork(boolean report) {
        if (work == WorkTask.NONE) return;
        if (!report) lastJob = WorkTask.NONE;
        startWork(WorkTask.RETURN);
    }

    /** "Stop": come back only when there is something to hand over. */
    public void cancelWork() {
        lastJob = WorkTask.NONE;
        if (carry.isEmpty()) {
            work = WorkTask.NONE;
            this.getNavigation().stop();
        } else {
            startWork(WorkTask.RETURN);
        }
    }

    public net.minecraft.world.SimpleContainer carry() {
        return carry;
    }

    public boolean isCarryFull() {
        for (int i = 0; i < carry.getContainerSize(); i++) {
            ItemStack s = carry.getItem(i);
            if (s.isEmpty() || s.getCount() < s.getMaxStackSize()) return false;
        }
        return true;
    }

    public int carriedFood() {
        int n = 0;
        for (int i = 0; i < carry.getContainerSize(); i++) if (carry.getItem(i).isEdible()) n += carry.getItem(i).getCount();
        return n;
    }

    public int carriedCount() {
        int n = 0;
        for (int i = 0; i < carry.getContainerSize(); i++) n += carry.getItem(i).getCount();
        return n;
    }

    /** Puts gathered items into the carry bag; whatever does not fit is dropped where it was gathered. */
    public void store(ItemStack stack, BlockPos where) {
        if (stack.isEmpty()) return;
        ItemStack rest = carry.addItem(stack);
        if (!rest.isEmpty()) net.minecraft.world.level.block.Block.popResource(this.level(), where, rest);
    }

    /** Replants a harvested crop with one of its own seeds from the bag (no seed, no replant). */
    public void replant(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.CropBlock crop) {
        net.minecraft.world.item.Item seed = crop.asItem();
        if (seed == net.minecraft.world.item.Items.AIR || !level.getBlockState(pos).isAir()) return;
        BlockState plant = crop.getStateForAge(0);
        // farmland is enough (like a player planting seeds); other soils use the crop's own rule
        if (!(level.getBlockState(pos.below()).getBlock() instanceof net.minecraft.world.level.block.FarmBlock) && !plant.canSurvive(level, pos)) return;
        for (int i = 0; i < carry.getContainerSize(); i++) {
            ItemStack s = carry.getItem(i);
            if (s.is(seed)) {
                s.shrink(1);
                carry.setChanged();
                level.setBlock(pos, plant, 3);
                return;
            }
        }
    }

    public void reportBlocked() {
        if (blockedReported) return;
        blockedReported = true;
        if (getOwnerPlayer() instanceof ServerPlayer sp) DialogueManager.speak(this, sp, Component.translatable("brain.work.blocked"), 0);
    }

    /** Called by the work goal when the companion reached its owner. */
    public void arriveAtOwner(WorkTask task) {
        work = WorkTask.NONE;
        if (!(getOwnerPlayer() instanceof ServerPlayer sp)) return;
        if (task == WorkTask.RETURN) {
            int given = handOver(sp);
            WorkTask job = lastJob;
            lastJob = WorkTask.NONE;
            if (given > 0) {
                DialogueManager.speak(this, sp, Component.translatable("brain.work.done", given), 0);
                triggerAnim(CompanionAnimations.ACTION, "greet");
            } else if (job != WorkTask.NONE) {
                DialogueManager.speak(this, sp, Component.translatable("brain.work.nothing." + job.name().toLowerCase(Locale.ROOT)), 0);
            }
        }
    }

    /** Moves the carry bag into the owner's inventory (or drops it at their feet). Returns the item count. */
    public int handOver(Player owner) {
        int n = 0;
        for (int i = 0; i < carry.getContainerSize(); i++) {
            ItemStack s = carry.removeItemNoUpdate(i);
            if (s.isEmpty()) continue;
            n += s.getCount();
            if (!owner.getInventory().add(s)) owner.drop(s, false);
        }
        carry.setChanged();
        return n;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide && reason.shouldDestroy() && !carry.isEmpty()) {
            // recalled, re-summoned or defeated: never lose (or duplicate) what was gathered
            Player owner = getOwnerUUID() == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(getOwnerUUID());
            if (owner != null) handOver(owner);
            else for (int i = 0; i < carry.getContainerSize(); i++) {
                ItemStack s = carry.removeItemNoUpdate(i);
                if (!s.isEmpty()) this.spawnAtLocation(s);
            }
        }
        super.remove(reason);
    }

    // ------------------------------------------------------------------ stats

    /** Applies level/awakening/form stats. Only touches this entity's own attributes. */
    public void applyProgress(int level, int awakening, int bond, ItemStack[] equipment) {
        this.awakening = awakening;
        this.bond = bond;
        this.entityData.set(DATA_LEVEL, level);
        if (equipment != null) {
            EquipmentSlot[] order = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < order.length && i < equipment.length; i++) this.setItemSlot(order[i], equipment[i].copy());
        }
        recalcStats();
    }

    /** Owner rank (for the optional rank seal) and stage; call before {@link #applyProgress}. */
    public void applyOwner(com.animegacha.player.rank.Rank rank, int stage) {
        this.ownerRank = rank == null ? com.animegacha.player.rank.Rank.E : rank;
        this.stage = stage;
    }

    public com.animegacha.player.rank.Rank ownerRank() {
        return ownerRank;
    }

    public int stage() {
        return stage;
    }

    /** True when the owner's rank is below the character's requirement and the config uses SEAL mode. */
    public boolean isSealed() {
        CharacterDefinition def = definition();
        return def != null && com.animegacha.character.progression.Progression.sealed(ownerRank, def);
    }

    public void recalcStats() {
        CharacterDefinition def = definition();
        if (def == null) return;
        CharacterStats s = CharacterStats.at(def.baseStats, def.growth, getCompanionLevel(), awakening);
        FormDefinition f = currentForm();
        double scale = AGConfig.rarityStatScale(def.rarity) * com.animegacha.character.progression.Progression.finalBoost(getCompanionLevel());
        double hpMult = (f == null ? 1 : f.mult("health")) * AGConfig.COMPANION_HEALTH_MULTIPLIER.get() * scale
                * com.animegacha.character.progression.Progression.sealHealth(def, ownerRank);
        double atkMult = (f == null ? 1 : f.mult("attack")) * AGConfig.COMPANION_DAMAGE_MULTIPLIER.get() * scale
                * com.animegacha.character.progression.Progression.sealDamage(def, ownerRank);
        double defMult = f == null ? 1 : f.mult("defense");
        double spdMult = f == null ? 1 : f.mult("speed");
        float oldMax = this.getMaxHealth();
        float ratio = oldMax > 0 ? this.getHealth() / oldMax : 1F;
        setBase(Attributes.MAX_HEALTH, Math.max(1, s.health() * hpMult));
        setBase(Attributes.ATTACK_DAMAGE, Math.max(0, s.attack() * atkMult));
        setBase(Attributes.ARMOR, Math.min(30, s.defense() * defMult));
        setBase(Attributes.MOVEMENT_SPEED, Math.max(0.1, Math.min(0.6, s.speed() * spdMult)));
        setBase(Attributes.KNOCKBACK_RESISTANCE, Math.min(1.0, s.knockbackResistance() * (f == null ? 1 : f.mult("knockback_resistance"))));
        this.setHealth(Math.max(1F, this.getMaxHealth() * Math.min(1F, ratio)));
    }

    private void setBase(net.minecraft.world.entity.ai.attributes.Attribute attr, double v) {
        AttributeInstance inst = this.getAttribute(attr);
        if (inst != null) inst.setBaseValue(v);
    }

    public double magicPower() {
        CharacterDefinition def = definition();
        if (def == null) return 1;
        CharacterStats s = CharacterStats.at(def.baseStats, def.growth, getCompanionLevel(), awakening);
        FormDefinition f = currentForm();
        return s.magic() * (f == null ? 1 : f.mult("magic")) * AGConfig.rarityStatScale(def.rarity)
                * com.animegacha.character.progression.Progression.finalBoost(getCompanionLevel())
                * com.animegacha.character.progression.Progression.sealDamage(def, ownerRank);
    }

    /** Server-side head limits (LookControl / BodyRotationControl); the renderer clamps again on the client. */
    @Override
    public int getMaxHeadYRot() {
        return 70;
    }

    @Override
    public int getMaxHeadXRot() {
        return 40;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            CompanionAnimations.clientTick(this);
            return;
        }
        if (isDisplayOnly()) return;
        if (!validated) {
            validated = true;
            if (!isTemporary() && !validateToken()) {
                this.discard();
                return;
            }
        }
        if (lifetime > 0 && --lifetime == 0) {
            poof();
            this.discard();
            return;
        }
        if (++ownerCheckTimer >= 40) {
            ownerCheckTimer = 0;
            Player owner = getOwnerPlayer();
            if (owner == null && (getMode().follows() || isTemporary())) {
                // owner logged out / other dimension: the party manager re-summons later; never keep orphans
                if (isTemporary() || this.level().getServer() != null && this.level().getServer().getPlayerList().getPlayer(getOwnerUUID()) == null) {
                    this.discard();
                    return;
                }
            }
            if (owner instanceof ServerPlayer sp && !isTemporary()) {
                PartyManager.onCompanionHeartbeat(sp, this);
                DialogueManager.ambient(this, sp);
            }
        }
        TransformationManager.tick(this);
        if (this.tickCount % 20 == 0) com.animegacha.ability.AbilityExecutor.companionPassiveTick(this);
    }

    private boolean validateToken() {
        if (this.getServer() == null || getOwnerUUID() == null || getCharacterId() == null) return false;
        return CompanionWorldData.get(this.getServer()).isValid(getOwnerUUID(), getCharacterId(), token);
    }

    public void poof() {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        }
    }

    public boolean canSayLine(long gameTime, int cooldown) {
        if (gameTime - lastLineTick < cooldown) return false;
        lastLineTick = gameTime;
        return true;
    }

    // ------------------------------------------------------------------ combat & safety

    @Override
    public boolean isAlliedTo(Entity other) {
        if (AbilityTargeting.sameSide(this, other)) return true;
        return super.isAlliedTo(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (AbilityTargeting.sameSide(this, target)) return false;
        if (target instanceof Player && !AGConfig.ALLOW_PVP.get()) return false;
        return super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDisplayOnly()) return false;
        Entity attacker = source.getEntity();
        if (attacker != null && AbilityTargeting.sameSide(this, attacker)) return false;
        if (attacker instanceof Player p && !p.getUUID().equals(getOwnerUUID()) && !AGConfig.ALLOW_PVP.get()) return false;
        if (!this.level().isClientSide && source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            // Stuck inside blocks (e.g. summoned while the owner stands in a wall): try to step out next to the owner first.
            Player owner = getOwnerPlayer();
            if (owner != null && owner.level() == this.level() && com.animegacha.util.SafeTeleport.nearOwner(this, owner)) return false;
        }
        boolean r = super.hurt(source, amount);
        if (r && !this.level().isClientSide) {
            triggerAnim(CompanionAnimations.ACTION, "hurt");
            if (attacker instanceof LivingEntity le && getOwnerPlayer() instanceof ServerPlayer sp) {
                PartyManager.alertAllies(sp, this, le);
                DialogueManager.event(this, sp, "hurt", 300);
            }
        }
        return r;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean r = super.doHurtTarget(target);
        if (r) {
            triggerAnim(CompanionAnimations.ACTION, "attack");
            com.animegacha.ability.AbilityExecutor.applyCompanionPassives(this, target);
        }
        return r;
    }

    @Override
    public void swing(InteractionHand hand) {
        super.swing(hand);
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide && !isTemporary()) {
            PartyManager.onCompanionDeath(this);
        }
        super.die(source);
    }

    @Override
    protected void dropEquipment() {
        // equipment lives in player data: never drop (prevents duplication)
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(distance, multiplier * 0.3F, source);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return !isTemporary() && !isDisplayOnly() && super.shouldBeSaved();
    }

    @Override
    public boolean canChangeDimensions() {
        return false; // the party manager moves companions with their owner safely instead
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getUUID().equals(getOwnerUUID()) || isTemporary()) return InteractionResult.PASS;
        if (this.level().isClientSide) return InteractionResult.SUCCESS;
        ServerPlayer sp = (ServerPlayer) player;
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && held.isEmpty()) {
            CompanionMode next = getMode().next();
            PartyManager.setMode(sp, getCharacterId(), next);
            sp.displayClientMessage(Component.translatable("animegacha.msg.mode_set", getDisplayName(), next.title()), true);
            return InteractionResult.CONSUME;
        }
        if (!held.isEmpty() && BondManager.tryGift(sp, this, held)) {
            return InteractionResult.CONSUME;
        }
        BondManager.talk(sp, this);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    // ------------------------------------------------------------------ persistence

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Character", this.entityData.get(DATA_CHARACTER));
        tag.putString("Form", getForm());
        tag.putString("Costume", getCostume());
        if (getOwnerUUID() != null) tag.putUUID("Owner", getOwnerUUID());
        if (token != null) tag.putUUID("Token", token);
        tag.putInt("Mode", getMode().ordinal());
        tag.putInt("CLevel", getCompanionLevel());
        tag.putInt("Awakening", awakening);
        tag.putInt("Bond", bond);
        tag.putInt("FormTicks", formTicks);
        tag.putString("OwnerRank", ownerRank.name());
        tag.putInt("Stage", stage);
        if (home != null) tag.putLong("Home", home.asLong());
        if (!carry.isEmpty()) tag.put("Carry", carry.createTag());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_CHARACTER, tag.getString("Character"));
        this.entityData.set(DATA_FORM, tag.contains("Form") ? tag.getString("Form") : "base");
        this.entityData.set(DATA_COSTUME, tag.contains("Costume") ? tag.getString("Costume") : "default");
        if (tag.hasUUID("Owner")) setOwnerUUID(tag.getUUID("Owner"));
        token = tag.hasUUID("Token") ? tag.getUUID("Token") : null;
        this.entityData.set(DATA_MODE, tag.getInt("Mode"));
        this.entityData.set(DATA_LEVEL, Math.max(1, tag.getInt("CLevel")));
        awakening = tag.getInt("Awakening");
        bond = tag.getInt("Bond");
        formTicks = tag.getInt("FormTicks");
        if (tag.contains("OwnerRank")) ownerRank = com.animegacha.player.rank.Rank.byName(tag.getString("OwnerRank"));
        stage = tag.contains("Stage") ? tag.getInt("Stage") : com.animegacha.character.progression.Progression.stageForLevel(getCompanionLevel());
        if (tag.contains("Home")) {
            home = BlockPos.of(tag.getLong("Home"));
            CompanionMode m = getMode();
            if (m == CompanionMode.WAIT || m == CompanionMode.WANDER) restrictTo(home, m == CompanionMode.WANDER ? 12 : 2);
        }
        if (tag.contains("Carry")) carry.fromTag(tag.getList("Carry", net.minecraft.nbt.Tag.TAG_COMPOUND));
        validated = false;
    }

    @Override
    public Component getName() {
        if (this.hasCustomName()) return super.getName();
        CharacterDefinition def = definition();
        return def != null ? def.name() : super.getName();
    }

    @Override
    protected Component getTypeName() {
        CharacterDefinition def = definition();
        return def != null ? def.name() : super.getTypeName();
    }

    @Override
    public boolean shouldShowName() {
        return !isDisplayOnly() && super.shouldShowName();
    }

    // ------------------------------------------------------------------ GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        CompanionAnimations.register(this, controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
