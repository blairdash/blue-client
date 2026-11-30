package com.blairdash.blueclient.features;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.RotationAxis;

/** Version specific drawing for the Armor HUD mode (1.21.4: render layer functions, MatrixStack). */
final class ArmorGfx {
    private ArmorGfx() { }
    private static final Identifier HOTBAR = Identifier.ofVanilla("hud/hotbar");
    private static final Identifier OFFHAND = Identifier.ofVanilla("hud/hotbar_offhand_left");
    private static final Identifier WARN = Identifier.of("clientmod", "textures/gui/armorhud_warn.png");
    private static final Identifier[] EMPTY = { Identifier.ofVanilla("container/slot/helmet"), Identifier.ofVanilla("container/slot/chestplate"),
            Identifier.ofVanilla("container/slot/leggings"), Identifier.ofVanilla("container/slot/boots") };

    static void begin(DrawContext g, int x, int y, boolean vertical, int size) {
        g.getMatrices().push();
        g.getMatrices().translate((float) x, (float) y, 0f);
        if (vertical) { g.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90f)); g.getMatrices().translate(0f, (float) -size, 0f); }
    }
    static void end(DrawContext g) { g.getMatrices().pop(); }
    static void hotbar(DrawContext g, int u, int v, int x, int y, int w, int h) { g.drawGuiTexture(RenderLayer::getGuiTextured, HOTBAR, 182, 22, u, v, x, y, w, h); }
    static void offhand(DrawContext g, int u, int v, int x, int y, int w, int h) { g.drawGuiTexture(RenderLayer::getGuiTextured, OFFHAND, 29, 24, u, v, x, y, w, h); }
    static void emptyIcon(DrawContext g, int slot, int x, int y) { g.drawGuiTexture(RenderLayer::getGuiTextured, EMPTY[slot], x, y, 16, 16); }
    static void warn(DrawContext g, int x, int y) { g.drawTexture(RenderLayer::getGuiTextured, WARN, x, y, 0f, 0f, 8, 8, 8, 8); }
    static void overlay(DrawContext g, TextRenderer font, ItemStack s, int x, int y) { g.drawStackOverlay(font, s, x, y); }
    static int selected(PlayerEntity p) { return p.getInventory().selectedSlot; }
    static void breakSound(MinecraftClient c) { c.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_ITEM_BREAK, 1.0f)); }
}
