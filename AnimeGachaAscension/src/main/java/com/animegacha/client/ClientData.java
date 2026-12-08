package com.animegacha.client;

import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGClientConfig;
import com.animegacha.gacha.GachaService;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;

/** Client-side mirror of the local player's data (read-only; every change goes through the server). */
public final class ClientData {
    public static final PlayerData DATA = new PlayerData();
    public static float mana, stamina, maxMana = 1, maxStamina = 1;
    public static int version;
    public static boolean received;

    private ClientData() {}

    public static void receive(CompoundTag tag) {
        DATA.load(tag);
        received = true;
        version++;
    }

    public static void receiveResources(float m, float s, float mm, float ms) {
        mana = m;
        stamina = s;
        maxMana = Math.max(1, mm);
        maxStamina = Math.max(1, ms);
    }

    public static void receiveGacha(List<GachaService.PullResult> results) {
        if (results.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (AGClientConfig.SKIP_SUMMON_ANIMATION.get()) {
            mc.setScreen(new com.animegacha.client.gui.SummonRevealScreen(mc.screen, new ArrayList<>(results), true));
        } else {
            mc.setScreen(new com.animegacha.client.gui.SummonRevealScreen(mc.screen, new ArrayList<>(results), false));
        }
    }

    public static void reset() {
        DATA.load(new CompoundTag());
        received = false;
        version++;
    }
}
