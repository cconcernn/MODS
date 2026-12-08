package com.animegacha.character.ai;

import com.animegacha.AnimeGacha;
import net.minecraft.network.chat.Component;

public enum CompanionMode {
    FOLLOW, WAIT, DEFEND, AGGRESSIVE, PASSIVE, WANDER, SUPPORT;

    public Component title() {
        return Component.translatable("mode." + AnimeGacha.MODID + "." + name().toLowerCase());
    }

    public static CompanionMode byId(int i) {
        return i >= 0 && i < values().length ? values()[i] : FOLLOW;
    }

    public CompanionMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public boolean follows() {
        return this != WAIT && this != WANDER;
    }
}
