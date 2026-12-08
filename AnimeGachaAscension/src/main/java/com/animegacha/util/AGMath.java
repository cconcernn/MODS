package com.animegacha.util;

public final class AGMath {
    private AGMath() {}

    /**
     * Diminishing-returns curve. Initial slope equals {@code perPoint}; result asymptotically approaches {@code max}.
     */
    public static double diminishing(double points, double perPoint, double max) {
        if (points <= 0 || perPoint <= 0 || max <= 0) return 0;
        double k = perPoint / max;
        return max * (1.0 - Math.exp(-k * points));
    }

    public static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
