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
        modBus.addListener(this::configLoaded);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::migrateConfig);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, AGConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, AGClientConfig.SPEC);
        // COMMON, never synced to clients: may hold an API key
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, com.animegacha.brain.AIConfig.SPEC, "animegacha-ai.toml");
    }

    private static volatile net.minecraftforge.fml.config.ModConfig serverConfig;
    private static volatile net.minecraftforge.fml.config.ModConfig aiConfig;

    /** Re-reads config/animegacha-ai.toml (used by /animegacha brain_reload). */
    public static boolean reloadAIConfig() {
        net.minecraftforge.fml.config.ModConfig mc = aiConfig;
        if (mc == null || !(mc.getConfigData() instanceof com.electronwill.nightconfig.core.file.FileConfig fc)) return false;
        fc.load();
        com.animegacha.brain.AIConfig.SPEC.afterReload();
        return true;
    }

    /** Only remembers where the server config lives: nothing is written while Forge is loading it (see migrateConfig). */
    private void configLoaded(net.minecraftforge.fml.event.config.ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == com.animegacha.brain.AIConfig.SPEC) aiConfig = event.getConfig();
        if (event.getConfig().getSpec() != AGConfig.SPEC) return;
        serverConfig = event.getConfig();
    }

    private void migrateConfig(net.minecraftforge.event.server.ServerStartedEvent event) {
        try {
            net.minecraftforge.fml.config.ModConfig mc = serverConfig;
            if (mc == null) return;
            int n = AGConfig.migrateFile(mc.getFullPath());
            if (n < 0) return;
            // the file was replaced atomically; read it into the loaded config so memory and file agree (otherwise
            // Forge would write the old in-memory values back when the server stops)
            if (mc.getConfigData() instanceof com.electronwill.nightconfig.core.file.FileConfig fc) fc.load();
            AGConfig.SPEC.afterReload();
            LOGGER.info("Anime Gacha: server config updated for 1.1.0 ({} value(s) that were still old 1.0.0 defaults were changed; custom values kept).", n);
        } catch (Exception e) {
            LOGGER.error("Anime Gacha: could not update the server config for 1.1.0; it is left unchanged", e);
        }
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
