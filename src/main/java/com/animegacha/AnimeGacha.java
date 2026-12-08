package com.animegacha;

import com.animegacha.ability.registry.AbilityTypes;
import com.animegacha.capability.AGCapabilities;
import com.animegacha.character.CompanionEntity;
import com.animegacha.config.AGClientConfig;
import com.animegacha.config.AGConfig;
import com.animegacha.network.AGNetwork;
import com.animegacha.registry.*;
import com.mojang.logging.LogUtils;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Anime Gacha: Ascension — entry point. Only registration happens here; all systems live in their packages.
 * Client-only classes are referenced exclusively from {@code com.animegacha.client} (loaded on the client dist only).
 */
@Mod(AnimeGacha.MODID)
public class AnimeGacha {
    public static final String MODID = "animegacha";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AnimeGacha() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModCreativeTab.TABS.register(modBus);
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::attributes);
        modBus.addListener(AGCapabilities::register);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, AGConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, AGClientConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            AGNetwork.register();
            AbilityTypes.bootstrap();
        });
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.COMPANION.get(), CompanionEntity.createAttributes().build());
    }
}
