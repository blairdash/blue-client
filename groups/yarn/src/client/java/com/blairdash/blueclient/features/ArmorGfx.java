package com.blairdash.blueclient.features;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

/** Version specific drawing for the Armor HUD mode (1.21.6+: render pipelines, 2D matrix stack). */
final class ArmorGfx {
    private ArmorGfx() { }
    private static final Identifier HOTBAR = Identifier.ofVanilla("hud/hotbar");
    private static final Identifier OFFHAND = Identifier.ofVanilla("hud/hotbar_offhand_left");
    private static final Identifier WARN = Identifier.of("clientmod", "textures/gui/armorhud_warn.png");
    private static final Identifier[] EMPTY = { Identifier.ofVanilla("container/slot/helmet"), Identifier.ofVanilla("container/slot/chestplate"),
            Identifier.ofVanilla("container/slot/leggings"), Identifier.ofVanilla("container/slot/boots") };

    static void begin(DrawContext g, int x, int y, boolean vertical, int size) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate((float) x, (float) y);
        if (vertical) { g.getMatrices().rotate((float) (Math.PI / 2)); g.getMatrices().translate(0f, (float) -size); }
    }
    static void end(DrawContext g) { g.getMatrices().popMatrix(); }
    static void hotbar(DrawContext g, int u, int v, int x, int y, int w, int h) { g.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HOTBAR, 182, 22, u, v, x, y, w, h, 0xFFFFFFFF); }
    static void offhand(DrawContext g, int u, int v, int x, int y, int w, int h) { g.drawGuiTexture(RenderPipelines.GUI_TEXTURED, OFFHAND, 29, 24, u, v, x, y, w, h, 0xFFFFFFFF); }
    static void emptyIcon(DrawContext g, int slot, int x, int y) { g.drawGuiTexture(RenderPipelines.GUI_TEXTURED, EMPTY[slot], x, y, 16, 16); }
    static void warn(DrawContext g, int x, int y) { g.drawTexture(RenderPipelines.GUI_TEXTURED, WARN, x, y, 0f, 0f, 8, 8, 8, 8); }
    static void overlay(DrawContext g, TextRenderer font, ItemStack s, int x, int y) { g.drawStackOverlay(font, s, x, y); }
    static int selected(PlayerEntity p) { return p.getInventory().getSelectedSlot(); }
    static void breakSound(MinecraftClient c) { c.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_ITEM_BREAK, 1.0f)); }
}
