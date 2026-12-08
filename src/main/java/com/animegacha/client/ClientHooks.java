package com.animegacha.client;

import com.animegacha.client.gui.*;
import net.minecraft.client.Minecraft;

/** Entry points called from common code through DistExecutor (client dist only). */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openMenu(int tab) {
        Minecraft.getInstance().setScreen(AGScreen.create(tab));
    }
}
