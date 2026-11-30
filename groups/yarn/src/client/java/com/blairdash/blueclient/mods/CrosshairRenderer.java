package com.blairdash.blueclient.mods;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the crosshair as filled rectangles {x1, y1, x2, y2, argb, blend}. No Minecraft types here, so every
 * game version draws it the same way. {@code blend} (index 5, only on shape rectangles) is 1 when the rectangle is
 * drawn with vanilla's inverting blend, 0 for outlines. Profiles: 0 Normal, 1 Friendly, 2 Enemy, 3 Elytra.
 */
public final class CrosshairRenderer {
    private CrosshairRenderer() { }

    public static final String[] SHAPES = { "Cross", "Circle", "Circle + dot", "Square", "Triangle", "Arrow", "X", "Dot" };
    public static final String[] SCALE_MODES = { "Custom (scale slider)", "Small", "Normal", "Large", "Auto (follows GUI scale)" };
    public static final String[] PROFILES = { "", "friendly_", "enemy_", "elytra_" };

    /** Set by the overlay every frame: the player's health in hearts and the GUI scale factor. */
    public static float hearts = 10f;
    public static double guiScale = 2;

    private static BlueMod holder;
    private static Setting st(String id) {
        if (holder == null) holder = ModManager.get("crosshair_opts");
        return holder.setting(id);
    }

    /** Which profile applies. {@code teammateTarget}: friend / passive mob; {@code enemyTarget}: hostile mob or visible non-friend player. */
    public static int pickProfile(boolean elytra, boolean teammateTarget, boolean enemyTarget, boolean enemyEnabled) {
        if (elytra && st("elytra").b) return 3;
        if (teammateTarget && st("friendly").b) return 1;
        if (enemyTarget && enemyEnabled) return 2;
        return 0;
    }

    /** Spread added to the gap from a drawn bow and from an attack swing (pixels). */
    public static double dynamic(boolean usingBow, int bowTicks, float swing) {
        double d = 0;
        if (usingBow) { double t = Math.min(bowTicks / 20.0, 1.0); d += st("dyn_bow").n * (1 - t * t); }
        if (swing > 0f && swing < 1f) { double k = 1 - swing; d += st("dyn_attack").n * k * k; }
        return d;
    }

    private static double scaleFor(String p) {
        int mode = st(p + "scale_mode").idx;
        switch (mode) {
            case 1: return 0.75;
            case 2: return 1.0;
            case 3: return 1.5;
            case 4: return Math.max(0.25, Math.min(4.0, 2.0 / Math.max(1.0, guiScale)));
            default: return Math.max(0.25, st(p + "scale").n);
        }
    }

    /** Turns the color toward red as health drops under the threshold (hearts). */
    static int healthShift(int argb) {
        if (!st("health_shift").b) return argb;
        double th = Math.max(1, st("health_threshold").n);
        if (hearts > th) return argb;
        double t = Math.max(0, Math.min(1, 1 - hearts / th));
        int a = argb >>> 24, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        r = (int) Math.round(r + (255 - r) * t); g = (int) Math.round(g * (1 - t) + 40 * t); b = (int) Math.round(b * (1 - t) + 40 * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static List<int[]> build(int cx, int cy, int profile, double dynamic) {
        String p = PROFILES[profile];
        int vb = st(p + "vanilla_blending").b ? 1 : 0;
        List<int[]> out = new ArrayList<>();
        int color = healthShift(st(p + "color").color);
        if (st(p + "custom").b) {
            for (int[] q : PixelCrosshair.pixelRects(cx, cy, profile, dynamic / 8.0)) out.add(new int[] { q[0], q[1], q[2], q[3], q[4], vb });
            return out;
        }
        double scale = scaleFor(p);
        int shape = Math.max(0, Math.min(SHAPES.length - 1, st(p + "shape").idx));
        int size = Math.max(2, (int) Math.round(st(p + "size").n * scale));
        double hs = st(p + "height").n;
        int height = hs <= 0 ? size : Math.max(2, (int) Math.round(hs * scale));
        int thick = Math.max(1, (int) Math.round(st(p + "thickness").n * scale));
        int extra = (int) Math.round(dynamic * 2);
        int gap = (int) Math.round(st(p + "gap").n * scale) + extra;
        int dot = st(p + "dot").b ? Math.max(1, (int) Math.round(st(p + "dot_size").n * scale)) : 0;
        if (shape == 2) dot = Math.max(dot, Math.max(2, (int) Math.round(2 * scale)));
        if (shape == 7) dot = Math.max(dot, Math.max(2, (int) Math.round(3 * scale)));
        if (dot > 0 && st(p + "dot_dynamic").b) dot += extra;

        List<int[]> shapeRects = new ArrayList<>();
        switch (shape) {
            case 1: case 2: ring(shapeRects, cx, cy, size / 2.0 + extra, thick); break;
            case 3: square(shapeRects, cx, cy, size / 2 + extra, thick); break;
            case 4: triangle(shapeRects, cx, cy, size + extra, size / 2 + extra, thick); break;
            case 5: arrow(shapeRects, cx, cy, size / 2 + extra, thick); break;
            case 6: xShape(shapeRects, cx, cy, size / 2, height / 2, gap, thick); break;
            case 7: break;
            default: cross(shapeRects, cx, cy, size / 2, height / 2, gap, thick); break;
        }
        List<int[]> dotRects = new ArrayList<>();
        if (dot > 0) {
            if (st(p + "dot_circle").b) disc(dotRects, cx, cy, dot / 2.0);
            else dotRects.add(new int[] { cx - dot / 2, cy - dot / 2, cx - dot / 2 + dot, cy - dot / 2 + dot });
        }

        boolean outline = st(p + "outline").b, dotOutline = st(p + "dot_outline").b;
        int o = Math.max(1, (int) st(p + "outline_thickness").n), oc = st(p + "outline_color").color;
        if (outline) for (int[] r : shapeRects) out.add(new int[] { r[0] - o, r[1] - o, r[2] + o, r[3] + o, oc, 0 });
        if (outline || dotOutline) for (int[] r : dotRects) out.add(new int[] { r[0] - o, r[1] - o, r[2] + o, r[3] + o, oc, 0 });
        for (int[] r : shapeRects) out.add(new int[] { r[0], r[1], r[2], r[3], color, vb });
        int dotColor = st(p + "dot_custom_color").b ? st(p + "dot_color").color : color;
        for (int[] r : dotRects) out.add(new int[] { r[0], r[1], r[2], r[3], dotColor, vb });
        return out;
    }

    private static void cross(List<int[]> o, int cx, int cy, int lenX, int lenY, int gap, int t) {
        int s = t % 2; // odd thickness is centered on a pixel, so the far arms start one pixel later to stay symmetric
        if (lenX > 0) {
            o.add(new int[] { cx - gap - lenX, cy - t / 2, cx - gap, cy - t / 2 + t });
            o.add(new int[] { cx + gap + s, cy - t / 2, cx + gap + s + lenX, cy - t / 2 + t });
        }
        if (lenY > 0) {
            o.add(new int[] { cx - t / 2, cy - gap - lenY, cx - t / 2 + t, cy - gap });
            o.add(new int[] { cx - t / 2, cy + gap + s, cx - t / 2 + t, cy + gap + s + lenY });
        }
    }

    /** Four diagonal arms; each step is a t x t block. */
    private static void xShape(List<int[]> o, int cx, int cy, int lenX, int lenY, int gap, int t) {
        int len = Math.max(lenX, lenY), g = gap / 2;
        for (int i = g; i < g + len; i++) {
            int a = i, h = t / 2;
            o.add(new int[] { cx + a - h, cy + a - h, cx + a - h + t, cy + a - h + t });
            o.add(new int[] { cx - a - 1 - h + t % 2, cy + a - h, cx - a - 1 - h + t % 2 + t, cy + a - h + t });
            o.add(new int[] { cx + a - h, cy - a - 1 - h + t % 2, cx + a - h + t, cy - a - 1 - h + t % 2 + t });
            o.add(new int[] { cx - a - 1 - h + t % 2, cy - a - 1 - h + t % 2, cx - a - 1 - h + t % 2 + t, cy - a - 1 - h + t % 2 + t });
        }
    }

    private static void disc(List<int[]> o, int cx, int cy, double radius) {
        int rows = (int) Math.ceil(radius);
        for (int dy = -rows; dy < rows; dy++) {
            double yy = dy + 0.5;
            if (Math.abs(yy) > radius) continue;
            int xo = (int) Math.round(Math.sqrt(radius * radius - yy * yy));
            if (xo > 0) o.add(new int[] { cx - xo, cy + dy, cx + xo, cy + dy + 1 });
        }
        if (o.isEmpty()) o.add(new int[] { cx - 1, cy - 1, cx + 1, cy + 1 });
    }

    private static void ring(List<int[]> o, int cx, int cy, double radius, int t) {
        double inner = Math.max(0, radius - t);
        int rows = (int) Math.ceil(radius);
        for (int dy = -rows; dy < rows; dy++) {
            double yy = dy + 0.5;
            if (Math.abs(yy) > radius) continue;
            int xo = (int) Math.round(Math.sqrt(radius * radius - yy * yy));
            int xi = Math.abs(yy) < inner ? (int) Math.round(Math.sqrt(inner * inner - yy * yy)) : 0;
            if (xo <= 0) continue;
            if (xi <= 0) { o.add(new int[] { cx - xo, cy + dy, cx + xo, cy + dy + 1 }); continue; }
            o.add(new int[] { cx - xo, cy + dy, cx - xi, cy + dy + 1 });
            o.add(new int[] { cx + xi, cy + dy, cx + xo, cy + dy + 1 });
        }
    }

    private static void square(List<int[]> o, int cx, int cy, int h, int t) {
        t = Math.min(t, h);
        o.add(new int[] { cx - h, cy - h, cx + h, cy - h + t });
        o.add(new int[] { cx - h, cy + h - t, cx + h, cy + h });
        o.add(new int[] { cx - h, cy - h + t, cx - h + t, cy + h - t });
        o.add(new int[] { cx + h - t, cy - h + t, cx + h, cy + h - t });
    }

    private static void triangle(List<int[]> o, int cx, int cy, int height, int halfBase, int t) {
        if (height < 2) return;
        int top = cy - height / 2;
        int run = t + (int) Math.round((double) halfBase / height);
        for (int y = 0; y < height - t; y++) {
            int xe = (int) Math.round(halfBase * (y + 0.5) / height);
            int w = Math.min(run, Math.max(1, xe));
            o.add(new int[] { cx - xe, top + y, cx - xe + w, top + y + 1 });
            o.add(new int[] { cx + xe - w, top + y, cx + xe, top + y + 1 });
        }
        o.add(new int[] { cx - halfBase, top + height - t, cx + halfBase, top + height });
    }

    private static void arrow(List<int[]> o, int cx, int cy, int len, int t) {
        int top = cy - len / 2;
        for (int y = 0; y < len; y++) {
            o.add(new int[] { cx - y - t, top + y, cx - y, top + y + 1 });
            o.add(new int[] { cx + y, top + y, cx + y + t, top + y + 1 });
        }
    }
}
