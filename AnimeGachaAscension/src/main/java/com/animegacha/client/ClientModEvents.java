package com.animegacha.client;

import com.animegacha.AnimeGacha;
import com.animegacha.client.hud.AbilityHud;
import com.animegacha.client.renderer.CompanionRenderer;
import com.animegacha.registry.ModEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AnimeGacha.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.COMPANION.get(), CompanionRenderer::new);
        event.registerEntityRenderer(ModEntities.ABILITY_PROJECTILE.get(), NoopRenderer::new);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(KeyBindings.MENU);
        for (var k : KeyBindings.ABILITIES) event.register(k);
        event.register(KeyBindings.SUMMON_PARTY);
        event.register(KeyBindings.RECALL_ALL);
        event.register(KeyBindings.CYCLE_MODE);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("ability_hud", new AbilityHud());
    }
}
