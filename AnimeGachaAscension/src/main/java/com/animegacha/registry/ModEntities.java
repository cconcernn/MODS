package com.animegacha.registry;

import com.animegacha.AnimeGacha;
import com.animegacha.ability.effects.AbilityProjectile;
import com.animegacha.character.CompanionEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AnimeGacha.MODID);

    /** One generic entity type for every character: appearance and behaviour come from data. */
    public static final RegistryObject<EntityType<CompanionEntity>> COMPANION = ENTITIES.register("companion",
            () -> EntityType.Builder.<CompanionEntity>of(CompanionEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).updateInterval(2).build("animegacha:companion"));

    public static final RegistryObject<EntityType<AbilityProjectile>> ABILITY_PROJECTILE = ENTITIES.register("ability_projectile",
            () -> EntityType.Builder.<AbilityProjectile>of(AbilityProjectile::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(2).build("animegacha:ability_projectile"));

    private ModEntities() {}
}
