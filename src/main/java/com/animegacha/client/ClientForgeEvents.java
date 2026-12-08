package com.animegacha.client;

import com.animegacha.AnimeGacha;
import com.animegacha.network.AGNetwork;
import com.animegacha.network.packets.ActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AnimeGacha.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        while (KeyBindings.MENU.consumeClick()) ClientHooks.openMenu(0);
        for (int i = 0; i < KeyBindings.ABILITIES.length; i++) {
            while (KeyBindings.ABILITIES[i].consumeClick()) AGNetwork.sendToServer(new ActionPacket(ActionPacket.Action.USE_ABILITY, "", "", i));
        }
        while (KeyBindings.SUMMON_PARTY.consumeClick()) AGNetwork.sendToServer(ActionPacket.of(ActionPacket.Action.SUMMON_PARTY));
        while (KeyBindings.RECALL_ALL.consumeClick()) AGNetwork.sendToServer(ActionPacket.of(ActionPacket.Action.RECALL_ALL));
        while (KeyBindings.CYCLE_MODE.consumeClick()) AGNetwork.sendToServer(ActionPacket.of(ActionPacket.Action.CYCLE_MODES));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientData.reset();
    }
}
