package com.blairdash.blueclient.mods;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Small drawing shims so the shared mod code reads the same on every Minecraft version. */
public final class Draw {
    private Draw() { }
    public static void shadow(DrawContext ctx, TextRenderer f, String s, int x, int y, int color) { ctx.drawTextWithShadow(f, s, x, y, color); }
    public static void plain(DrawContext ctx, TextRenderer f, String s, int x, int y, int color, boolean shadow) { ctx.drawText(f, s, x, y, color, shadow); }
    public static void text(DrawContext ctx, MinecraftClient c, String s, int x, int y, int color, boolean shadow) { ctx.drawText(c.textRenderer, s, x, y, color, shadow); }
    public static int width(MinecraftClient c, String s) { return c.textRenderer.getWidth(s); }
    public static int guiW(DrawContext ctx) { return ctx.getScaledWindowWidth(); }
    public static int guiH(DrawContext ctx) { return ctx.getScaledWindowHeight(); }
    public static void push(DrawContext ctx, float s) { ctx.getMatrices().push(); ctx.getMatrices().scale(s, s, 1f); }
    public static void pop(DrawContext ctx) { ctx.getMatrices().pop(); }

    /** Draws crosshair rectangles; shape rectangles flagged 1 use vanilla's inverting blend when {@code blend} is set. */
    public static void crosshair(DrawContext ctx, java.util.List<int[]> rects, boolean blend) {
        java.util.List<int[]> inv = new java.util.ArrayList<>();
        for (int[] r : rects) {
            if (blend && r.length > 5 && r[5] == 1) inv.add(r); else ctx.fill(r[0], r[1], r[2], r[3], r[4]);
        }
        if (!inv.isEmpty()) fillInvert(ctx, inv);
    }

    public static void fillInvert(DrawContext ctx, java.util.List<int[]> rs) {
        ctx.draw();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SrcFactor.ONE_MINUS_DST_COLOR, com.mojang.blaze3d.platform.GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR, com.mojang.blaze3d.platform.GlStateManager.SrcFactor.ONE, com.mojang.blaze3d.platform.GlStateManager.DstFactor.ZERO);
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.render.GameRenderer::getPositionColorProgram);
        org.joml.Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        net.minecraft.client.render.BufferBuilder b = net.minecraft.client.render.Tessellator.getInstance().getBuffer();
        b.begin(net.minecraft.client.render.VertexFormat.DrawMode.QUADS, net.minecraft.client.render.VertexFormats.POSITION_COLOR);
        for (int[] r : rs) {
            int a = r[4] >>> 24, rr = (r[4] >> 16) & 255, g = (r[4] >> 8) & 255, bl = r[4] & 255;
            b.vertex(m, r[0], r[3], 0).color(rr, g, bl, a).next();
            b.vertex(m, r[2], r[3], 0).color(rr, g, bl, a).next();
            b.vertex(m, r[2], r[1], 0).color(rr, g, bl, a).next();
            b.vertex(m, r[0], r[1], 0).color(rr, g, bl, a).next();
        }
        net.minecraft.client.render.Tessellator.getInstance().draw();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
    }
}
