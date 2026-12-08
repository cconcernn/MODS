package com.animegacha.player.attributes;

import com.animegacha.AnimeGacha;
import net.minecraft.network.chat.Component;

public enum Stat {
    STR(0xD96060), AGI(0x6FBF8E), VIT(0xD9A05B), INT(0x6E8FE0), PER(0xA184E8), LUK(0xD9C46A);

    public final int color;

    Stat(int color) {
        this.color = color;
    }

    public Component title() {
        return Component.translatable("stat." + AnimeGacha.MODID + "." + name().toLowerCase());
    }

    public static Stat byName(String s) {
        for (Stat st : values()) if (st.name().equalsIgnoreCase(s)) return st;
        return null;
    }
}
