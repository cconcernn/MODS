package com.animegacha.util;

/** Keeps data-defined colours legible on Minecraft's dark chat / tooltip backgrounds. */
public final class TextColors {
    private TextColors() {}

    /** Lifts very dark colours towards white so names stay readable; bright colours are returned unchanged. */
    public static int readable(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        double lum = 0.299 * r + 0.587 * g + 0.114 * b;
        if (lum >= 110) return rgb & 0xFFFFFF;
        double t = (110 - lum) / 255.0 + 0.25;
        r = (int) (r + (255 - r) * t);
        g = (int) (g + (255 - g) * t);
        b = (int) (b + (255 - b) * t);
        return (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }
}
