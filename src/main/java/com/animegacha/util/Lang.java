package com.animegacha.util;

import com.animegacha.AnimeGacha;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class Lang {
    private Lang() {}

    public static MutableComponent tr(String key, Object... args) {
        return Component.translatable(AnimeGacha.MODID + "." + key, args);
    }

    public static String key(String key) {
        return AnimeGacha.MODID + "." + key;
    }
}
