package com.blairdash.blueclient.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small drawing shims so the shared mod code reads the same on every Minecraft version. */
public final class Draw {
    private Draw() { }
    public static void shadow(GuiGraphicsExtractor ctx, Font f, String s, int x, int y, int color) { ctx.text(f, s, x, y, color, true); }
    public static void plain(GuiGraphicsExtractor ctx, Font f, String s, int x, int y, int color, boolean shadow) { ctx.text(f, s, x, y, color, shadow); }
    public static void text(GuiGraphicsExtractor ctx, Minecraft c, String s, int x, int y, int color, boolean shadow) { ctx.text(c.font, s, x, y, color, shadow); }
    public static int width(Minecraft c, String s) { return c.font.width(s); }
    public static int guiW(GuiGraphicsExtractor ctx) { return ctx.guiWidth(); }
    public static int guiH(GuiGraphicsExtractor ctx) { return ctx.guiHeight(); }
    public static void push(GuiGraphicsExtractor ctx, float s) { ctx.pose().pushMatrix(); ctx.pose().scale(s, s); }
    public static void pop(GuiGraphicsExtractor ctx) { ctx.pose().popMatrix(); }

    /** Draws crosshair rectangles; shape rectangles flagged 1 use vanilla's inverting blend when {@code blend} is set. */
    public static void crosshair(GuiGraphicsExtractor ctx, java.util.List<int[]> rects, boolean blend) {
        java.util.List<int[]> inv = new java.util.ArrayList<>();
        for (int[] r : rects) {
            if (blend && r.length > 5 && r[5] == 1) inv.add(r); else ctx.fill(r[0], r[1], r[2], r[3], r[4]);
        }
        if (!inv.isEmpty()) fillInvert(ctx, inv);
    }

    public static void fillInvert(GuiGraphicsExtractor ctx, java.util.List<int[]> rs) {
        for (int[] r : rs) ctx.fill(net.minecraft.client.renderer.RenderPipelines.GUI_INVERT, r[0], r[1], r[2], r[3], r[4]);
    }
}
