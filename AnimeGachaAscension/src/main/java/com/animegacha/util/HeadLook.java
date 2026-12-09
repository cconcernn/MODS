package com.animegacha.util;

import net.minecraft.util.Mth;

/**
 * Pure math for companion head rotation (shared by the renderer and the GameTests).
 * <p>
 * All angles are degrees. The result is always an absolute angle relative to the body, wrapped to [-180, 180]
 * before clamping, so crossing the 180° boundary never produces a 360° spin, and nothing is ever added to the
 * previous frame's value.
 */
public final class HeadLook {
    /** Fraction of the look-at yaw kept while walking/running out of combat: the head mostly faces the path. */
    public static final float MOVING_YAW_WEIGHT = 0.35F;
    public static final float MOVING_PITCH_WEIGHT = 0.5F;

    private HeadLook() {}

    public static float clampYaw(float netHeadYaw, float limit) {
        return Mth.clamp(Mth.wrapDegrees(netHeadYaw), -limit, limit);
    }

    public static float clampPitch(float pitch, float limit) {
        return Mth.clamp(Mth.wrapDegrees(pitch), -limit, limit);
    }

    /** Target angles for this frame. {@code combat} = has a target; {@code moving} = walking/running. */
    public static float[] target(float netHeadYaw, float pitch, boolean moving, boolean combat, float yawLimit, float pitchLimit) {
        float yaw = clampYaw(netHeadYaw, yawLimit);
        float p = clampPitch(pitch, pitchLimit);
        if (moving && !combat) {
            yaw *= MOVING_YAW_WEIGHT;
            p *= MOVING_PITCH_WEIGHT;
        }
        return new float[]{yaw, p};
    }

    /**
     * Frame-rate independent exponential smoothing. {@code dtTicks} is the elapsed game time (ticks, fractional);
     * {@code rate} is how fast the angle converges (per tick). Both inputs are already clamped, so the output stays
     * inside the limits.
     */
    public static float approach(float current, float target, double dtTicks, double rate) {
        if (!Float.isFinite(current)) current = 0F;
        double dt = Math.max(0, Math.min(20, dtTicks));
        double k = 1.0 - Math.exp(-rate * dt);
        return (float) (current + (target - current) * k);
    }
}
