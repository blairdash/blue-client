package com.blairdash.blueclient.mods;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the Attack Indicator as filled rectangles {x1, y1, x2, y2, argb}. The indicator lives in a 24x24 box whose
 * top-left is (x, y). No Minecraft types here; the options come from the "attack_indicator" mod's settings.
 */
public final class IndicatorRenderer {
    private IndicatorRenderer() { }

    public static final String[] MODES = { "Vanilla", "Vanilla icon", "Progress", "Indicator", "Indicator dot" };
    public static final int BOX = 24;

    private static int lerp(int a, int b, float t) {
        int r = 0;
        for (int sh = 24; sh >= 0; sh -= 8) {
            int ca = (a >>> sh) & 255, cb = (b >>> sh) & 255;
            r |= (Math.round(ca + (cb - ca) * t) & 255) << sh;
        }
        return r;
    }

    private static void rect(List<int[]> o, int x1, int y1, int x2, int y2, int c) { if (x2 > x1 && y2 > y1) o.add(new int[] { x1, y1, x2, y2, c }); }

    private static void plus(List<int[]> o, int cx, int cy, int c) {
        rect(o, cx - 1, cy - 2, cx + 1, cy + 2, c);
        rect(o, cx - 2, cy - 1, cx + 2, cy + 1, c);
    }

    /** value 0..1 (negative = nothing), kind 0 melee / 1 cooldown / 2 bow / 3 consumable. */
    public static List<int[]> build(BlueMod m, int x, int y, float value, boolean ready, int kind) {
        List<int[]> o = new ArrayList<>();
        if (value < 0) return o;
        value = Math.max(0f, Math.min(1f, value));
        int mode = m.setting("mode").idx;
        boolean always = m.setting("always_show").b;
        if (!always && value >= 1f && !ready && kind == 0) return o;

        boolean dyn = m.setting("dynamic_color").b;
        int base = m.setting("color").color;
        int col = dyn ? lerp(m.setting("color_low").color, m.setting("color_high").color, value) : base;
        boolean blendOn = m.setting("vanilla_blending").b && !dyn; // drawn with vanilla's inverting blend
        boolean recolor = dyn || !m.setting("vanilla_blending").b;

        if (m.setting("background").b) rect(o, x, y, x + BOX, y + BOX, m.setting("bg_color").color);
        if (m.setting("border").b) {
            int t = Math.max(1, (int) Math.round(m.setting("border_thickness").n)), bc = m.setting("border_color").color;
            rect(o, x, y, x + BOX, y + t, bc);
            rect(o, x, y + BOX - t, x + BOX, y + BOX, bc);
            rect(o, x, y + t, x + t, y + BOX - t, bc);
            rect(o, x + BOX - t, y + t, x + BOX, y + BOX - t, bc);
        }

        int content = o.size();
        switch (mode) {
            case 1: { // hotbar-style cooldown square, fills from the bottom
                rect(o, x + 3, y + 3, x + 21, y + 21, 0xFF373737);
                rect(o, x + 4, y + 4, x + 20, y + 20, 0xFF8B8B8B);
                int h = Math.min(16, (int) Math.floor(value * 17));
                rect(o, x + 4, y + 20 - h, x + 20, y + 20, recolor ? (col & 0x00FFFFFF) | 0xA0000000 : 0x9FFFFFFF);
                if (ready) plus(o, x + 12, y + 12, 0xFF373737);
                break;
            }
            case 2: { // thin progress bar with a shadow
                boolean hz = m.setting("horizontal").b;
                int len = 16, fill = Math.round(len * value);
                if (hz) {
                    rect(o, x + 5, y + 12, x + 21, y + 13, 0x90000000);
                    rect(o, x + 4, y + 11, x + 20, y + 12, 0x40FFFFFF);
                    rect(o, x + 4, y + 11, x + 4 + fill, y + 12, col);
                    if (ready) plus(o, x + 12, y + 6, col);
                } else {
                    rect(o, x + 12, y + 5, x + 13, y + 21, 0x90000000);
                    rect(o, x + 11, y + 4, x + 12, y + 20, 0x40FFFFFF);
                    rect(o, x + 11, y + 20 - fill, x + 12, y + 20, col);
                    if (ready) plus(o, x + 17, y + 12, col);
                }
                break;
            }
            case 3: { // segmented bar
                int pips = (int) Math.floor(value * 8 + 0.0001f);
                boolean hz = m.setting("horizontal").b;
                for (int i = 0; i < 8; i++) {
                    int c = i < pips ? col : 0x40FFFFFF;
                    if (hz) rect(o, x + 4 + i * 2, y + 10, x + 5 + i * 2 + 1, y + 13, c);
                    else rect(o, x + 10, y + 18 - i * 2, x + 13, y + 20 - i * 2, c);
                }
                if (ready) plus(o, x + 12, y + 5, col);
                break;
            }
            case 4: { // round dot that fills from the bottom
                int cx = x + 12, cy = y + 12, r = 4;
                int fillTop = cy + r - Math.round(2 * r * value);
                for (int dy = -r; dy < r; dy++) {
                    double yy = dy + 0.5;
                    int xo = (int) Math.round(Math.sqrt(r * r - yy * yy));
                    if (xo <= 0) continue;
                    int ry = cy + dy;
                    rect(o, cx - xo, ry, cx + xo, ry + 1, ry >= fillTop ? col : 0x40FFFFFF);
                }
                if (ready) plus(o, cx, y + 4, col);
                break;
            }
            default: { // vanilla bar / "ready" mark, pixel for pixel
                List<int[]> v = ready ? VanillaIndicator.full(x + 4, y + 10) : VanillaIndicator.bar(x + 4, y + 10, value);
                for (int[] r : v) {
                    int c = r[4];
                    int rgb = c & 0xFFFFFF;
                    boolean light = rgb == 0xD7D9EA || rgb == 0xEAECF2 || rgb == 0xFFFFFF;
                    o.add(new int[] { r[0], r[1], r[2], r[3], recolor && light ? (c & 0xFF000000) | (col & 0xFFFFFF) : c });
                }
                break;
            }
        }
        if (blendOn) for (int i = content; i < o.size(); i++) { int[] q = o.get(i); o.set(i, new int[] { q[0], q[1], q[2], q[3], q[4], 1 }); }
        return o;
    }
}
