package com.animegacha.client.gui;

/** Dark graphite / muted violet palette with glowing accents. */
public final class Theme {
    public static final int BG = 0xF0121016;
    public static final int BG2 = 0xF0191621;
    public static final int PANEL = 0xE01D1A25;
    public static final int PANEL_HI = 0xE0272334;
    public static final int BORDER = 0xFF3A3348;
    public static final int ACCENT = 0xFF9B6BFF;
    public static final int ACCENT_SOFT = 0xFF6E52B8;
    public static final int ACCENT_GLOW = 0x669B6BFF;
    public static final int TEXT = 0xFFEDE8F7;
    public static final int MUTED = 0xFF9A93A8;
    public static final int DIM = 0xFF615B70;
    public static final int GOOD = 0xFF7BD89B;
    public static final int BAD = 0xFFE0605A;
    public static final int GOLD = 0xFFF2C94C;
    public static final int MANA = 0xFF5D8BF0;
    public static final int STAMINA = 0xFFE0B04F;
    public static final int HEALTH = 0xFFE0605A;

    private Theme() {}

    public static int rarity(int r) {
        return switch (r) {
            case 2 -> 0xFFA8A8A8;
            case 3 -> 0xFF5FA8E8;
            case 4 -> 0xFFA77BFF;
            case 5 -> 0xFFF2B84B;
            case 6 -> 0xFFFF4D6A;
            default -> 0xFFFFFFFF;
        };
    }

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0xFFFFFF);
    }
}
