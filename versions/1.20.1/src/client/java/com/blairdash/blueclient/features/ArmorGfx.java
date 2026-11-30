package com.blairdash.blueclient.features;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.RotationAxis;

/** Version specific drawing for the Armor HUD mode (1.20.1: widgets.png and item textures, MatrixStack). */
final class ArmorGfx {
    private ArmorGfx() { }
    private static final Identifier WIDGETS = new Identifier("textures/gui/widgets.png");
    private static final Identifier WARN = new Identifier("clientmod", "textures/gui/armorhud_warn.png");
    private static final Identifier[] EMPTY = { new Identifier("textures/item/empty_armor_slot_helmet.png"), new Identifier("textures/item/empty_armor_slot_chestplate.png"),
            new Identifier("textures/item/empty_armor_slot_leggings.png"), new Identifier("textures/item/empty_armor_slot_boots.png") };

    static void begin(DrawContext g, int x, int y, boolean vertical, int size) {
        g.getMatrices().push();
        g.getMatrices().translate((float) x, (float) y, 0f);
        if (vertical) { g.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90f)); g.getMatrices().translate(0f, (float) -size, 0f); }
    }
    static void end(DrawContext g) { g.getMatrices().pop(); }
    static void hotbar(DrawContext g, int u, int v, int x, int y, int w, int h) { g.drawTexture(WIDGETS, x, y, u, v, w, h); }
    static void offhand(DrawContext g, int u, int v, int x, int y, int w, int h) { g.drawTexture(WIDGETS, x, y, 24 + u, 22 + v, w, h); }
    static void emptyIcon(DrawContext g, int slot, int x, int y) { g.drawTexture(EMPTY[slot], x, y, 0f, 0f, 16, 16, 16, 16); }
    static void warn(DrawContext g, int x, int y) { g.drawTexture(WARN, x, y, 0f, 0f, 8, 8, 8, 8); }
    static void overlay(DrawContext g, TextRenderer font, ItemStack s, int x, int y) { g.drawItemInSlot(font, s, x, y); }
    static int selected(PlayerEntity p) { return p.getInventory().selectedSlot; }
    static void breakSound(MinecraftClient c) { c.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_ITEM_BREAK, 1.0f)); }
}
