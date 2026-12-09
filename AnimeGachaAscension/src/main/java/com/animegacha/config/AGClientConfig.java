package com.animegacha.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client-only presentation settings (config/animegacha-client.toml). */
public final class AGClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue HUD_ENABLED;
    public static final ForgeConfigSpec.EnumValue<Anchor> HUD_ANCHOR;
    public static final ForgeConfigSpec.IntValue HUD_OFFSET_X;
    public static final ForgeConfigSpec.IntValue HUD_OFFSET_Y;
    public static final ForgeConfigSpec.DoubleValue HUD_SCALE;
    public static final ForgeConfigSpec.DoubleValue HUD_OPACITY;
    public static final ForgeConfigSpec.BooleanValue SHOW_RESOURCE_BARS;
    public static final ForgeConfigSpec.BooleanValue SKIP_SUMMON_ANIMATION;
    public static final ForgeConfigSpec.DoubleValue CLIENT_PARTICLES;
    public static final ForgeConfigSpec.DoubleValue HEAD_YAW_LIMIT;
    public static final ForgeConfigSpec.DoubleValue HEAD_PITCH_LIMIT;
    public static final ForgeConfigSpec.DoubleValue HEAD_TURN_RATE;

    public enum Anchor { BOTTOM_LEFT, BOTTOM_RIGHT, TOP_LEFT, TOP_RIGHT, BOTTOM_CENTER }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("hud");
        HUD_ENABLED = b.define("enabled", true);
        HUD_ANCHOR = b.defineEnum("anchor", Anchor.BOTTOM_LEFT);
        HUD_OFFSET_X = b.defineInRange("offsetX", 6, -4000, 4000);
        HUD_OFFSET_Y = b.defineInRange("offsetY", 6, -4000, 4000);
        HUD_SCALE = b.defineInRange("scale", 1.0, 0.25, 4.0);
        HUD_OPACITY = b.defineInRange("opacity", 0.85, 0.05, 1.0);
        SHOW_RESOURCE_BARS = b.define("showResourceBars", true);
        b.pop();
        b.push("visuals");
        SKIP_SUMMON_ANIMATION = b.define("skipSummonAnimation", false);
        CLIENT_PARTICLES = b.comment("Client-side particle multiplier for mod effects").defineInRange("particles", 1.0, 0.0, 2.0);
        HEAD_YAW_LIMIT = b.comment("Maximum horizontal head turn of companions relative to the body, degrees (each side)").defineInRange("headYawLimit", 70.0, 0.0, 90.0);
        HEAD_PITCH_LIMIT = b.comment("Maximum vertical head turn of companions, degrees (up and down)").defineInRange("headPitchLimit", 40.0, 0.0, 60.0);
        HEAD_TURN_RATE = b.comment("How quickly the head follows its target (higher = snappier). 0.35 ~ reaches the target in about half a second").defineInRange("headTurnRate", 0.35, 0.02, 5.0);
        b.pop();
        SPEC = b.build();
    }

    private AGClientConfig() {}
}
