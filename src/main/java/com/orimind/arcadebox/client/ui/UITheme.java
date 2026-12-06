package com.orimind.arcadebox.client.ui;

/** OLED-палитра: чистый чёрный фон, тёмные панели, неоновые акценты. */
public final class UITheme {

    private UITheme() {}

    public static final int SCRIM = 0xE6000000;
    public static final int BG = 0xFF000000;

    public static final int PANEL = 0xFF0A0A0C;
    public static final int PANEL_HOVER = 0xFF131318;
    public static final int STROKE = 0xFF1C1C22;
    public static final int STROKE_SOFT = 0x33FFFFFF;

    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFF9A9AA6;
    public static final int TEXT_FAINT = 0xFF55555E;

    public static final int ACCENT = 0xFF6AA8FF;
    public static final int ACCENT_DURAK = 0xFF2E7DFF;
    public static final int ACCENT_UNO = 0xFFFF4D4D;
    public static final int ACCENT_PLINKO = 0xFF28D9A3;
    public static final int ACCENT_UPGRADER = 0xFFB06BFF;

    public static final int GOOD = 0xFF28D9A3;
    public static final int WARN = 0xFFFFC83D;
    public static final int BAD = 0xFFFF4D4D;

    public static int withAlpha(int argb, float factor) {
        int a = Math.round(((argb >>> 24) & 0xFF) * Easing.clamp01(factor));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int blend(int from, int to, float t) {
        float k = Easing.clamp01(t);
        int r = Math.round(Easing.lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, k));
        int g = Math.round(Easing.lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, k));
        int b = Math.round(Easing.lerp(from & 0xFF, to & 0xFF, k));
        int a = Math.round(Easing.lerp((from >>> 24) & 0xFF, (to >>> 24) & 0xFF, k));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
