package com.blairdash.blueclient.features;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Version specific drawing for the Armor HUD mode (26.x: GuiGraphicsExtractor, render pipelines, 2D matrix stack). */
final class ArmorGfx {
    private ArmorGfx() { }
    private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
    private static final Identifier OFFHAND = Identifier.withDefaultNamespace("hud/hotbar_offhand_left");
    private static final Identifier WARN = Identifier.fromNamespaceAndPath("clientmod", "textures/gui/armorhud_warn.png");
    private static final Identifier[] EMPTY = { Identifier.withDefaultNamespace("container/slot/helmet"), Identifier.withDefaultNamespace("container/slot/chestplate"),
            Identifier.withDefaultNamespace("container/slot/leggings"), Identifier.withDefaultNamespace("container/slot/boots") };

    static void begin(GuiGraphicsExtractor g, int x, int y, boolean vertical, int size) {
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        if (vertical) { g.pose().rotate((float) (Math.PI / 2)); g.pose().translate(0f, (float) -size); }
    }
    static void end(GuiGraphicsExtractor g) { g.pose().popMatrix(); }
    static void hotbar(GuiGraphicsExtractor g, int u, int v, int x, int y, int w, int h) { g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR, 182, 22, u, v, x, y, w, h, 0xFFFFFFFF); }
    static void offhand(GuiGraphicsExtractor g, int u, int v, int x, int y, int w, int h) { g.blitSprite(RenderPipelines.GUI_TEXTURED, OFFHAND, 29, 24, u, v, x, y, w, h, 0xFFFFFFFF); }
    static void emptyIcon(GuiGraphicsExtractor g, int slot, int x, int y) { g.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY[slot], x, y, 16, 16); }
    static void warn(GuiGraphicsExtractor g, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, WARN, x, y, 0f, 0f, 8, 8, 8, 8); }
    static void overlay(GuiGraphicsExtractor g, Font font, ItemStack s, int x, int y) { g.itemDecorations(font, s, x, y); }
    static int selected(Player p) { return p.getInventory().getSelectedSlot(); }
    static void breakSound(Minecraft c) { c.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ITEM_BREAK.value(), 1.0f)); }
}
