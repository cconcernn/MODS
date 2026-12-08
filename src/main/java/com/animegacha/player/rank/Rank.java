package com.animegacha.player.rank;

import com.animegacha.AnimeGacha;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Hunter ranks. Promotion needs the level AND completion of the rank trial quest. */
public enum Rank {
    E(1, 9, 0x9A9A9A, null),
    D(10, 19, 0x6FBF8E, "rank_trial_d"),
    C(20, 29, 0x6E9BE0, "rank_trial_c"),
    B(30, 49, 0xA184E8, "rank_trial_b"),
    A(50, 69, 0xE0B04F, "rank_trial_a"),
    S(70, 89, 0xE0605A, "rank_trial_s"),
    SS(90, 99, 0xE07AC0, "rank_trial_ss"),
    SSS(100, 100, 0xF2C94C, "rank_trial_sss");

    public final int minLevel;
    public final int maxLevel;
    public final int color;
    private final String trial;

    Rank(int minLevel, int maxLevel, int color, String trial) {
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.color = color;
        this.trial = trial;
    }

    public ResourceLocation trialQuest() {
        return trial == null ? null : new ResourceLocation(AnimeGacha.MODID, trial);
    }

    public Rank next() {
        return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
    }

    public Component title() {
        return Component.translatable("rank." + AnimeGacha.MODID + "." + name().toLowerCase());
    }

    public static Rank byName(String s) {
        if (s == null || s.isEmpty()) return E;
        try {
            return valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            return E;
        }
    }

    public boolean atLeast(Rank other) {
        return ordinal() >= other.ordinal();
    }
}
