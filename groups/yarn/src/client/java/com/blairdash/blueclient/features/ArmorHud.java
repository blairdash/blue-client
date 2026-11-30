package com.blairdash.blueclient.features;

import com.blairdash.blueclient.ModConfig;
import com.blairdash.blueclient.mods.Draw;
import com.blairdash.blueclient.mods.LegacyOptions;
import com.blairdash.blueclient.mods.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/**
 * Shows helmet, chestplate, leggings, boots, then (after a small gap) mainhand and offhand, each with
 * its item icon and remaining durability. X/Y is the top-left of the item icons; -1 = bottom-right.
 * "Horizontal layout" lays the slots out in a row (durability below each icon); the "Armor HUD" mode
 * hands everything over to {@link ArmorHudMode}.
 */
public class ArmorHud {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };
    private static final int ROW_HEIGHT = 18;
    private static final int ICON_SIZE = 16;
    private static final int HANDS_GAP = 6;
    private static final int FIRST_HAND_INDEX = 4;
    private static final int MARGIN = 4;
    private static final int TEXT_ROW = 10;
    private static final int VERTICAL_TEXT_LEFT = 36;

    private static Setting s(String id) { return LegacyOptions.s("armor_opts", id); }
    private static float sc() { return (float) s("scale").n; }
    private static int slots() { return s("hands").b ? SLOTS.length : FIRST_HAND_INDEX; }
    private static boolean horizontal() { return s("horizontal").b; }

    /** True when the "Armor HUD" mode (the standalone mod's layout and options) is selected and supported. */
    public static boolean armorHudMode() { return ArmorHudMode.active(); }

    // ---- size of the Blue Client layout, in unscaled pixels ------------------------------------
    private static int rawLength() { return (slots() - 1) * ROW_HEIGHT + (s("hands").b ? HANDS_GAP : 0) + ICON_SIZE; }

    public static int contentHeight() {
        if (armorHudMode()) return ArmorHudMode.boxH();
        int raw = horizontal() ? ICON_SIZE + (s("durability").b ? TEXT_ROW : 0) : rawLength();
        return Math.round(raw * sc());
    }

    public static int contentWidth() {
        if (armorHudMode()) return ArmorHudMode.boxW();
        return Math.round((horizontal() ? Math.max(rawLength(), ICON_SIZE) : ICON_SIZE) * sc());
    }

    /** How far the layout editor box extends left of the stored X (durability text sits left of the icons when vertical). */
    public static int layoutLeft() { return armorHudMode() || horizontal() ? 0 : VERTICAL_TEXT_LEFT; }
    public static int layoutWidth() { return armorHudMode() ? ArmorHudMode.boxW() : horizontal() ? contentWidth() : VERTICAL_TEXT_LEFT + ICON_SIZE; }

    public static int defaultX(int scaledWidth) {
        if (armorHudMode()) return ArmorHudMode.boxX();
        return horizontal()
                ? scaledWidth - contentWidth() - MARGIN - 2
                : scaledWidth - Math.round(ICON_SIZE * sc()) - MARGIN - 2;
    }

    public static int defaultY(int scaledHeight) {
        if (armorHudMode()) return ArmorHudMode.boxY();
        return scaledHeight - MARGIN - contentHeight();
    }

    public static int effectiveX(int scaledWidth) {
        if (armorHudMode()) return ArmorHudMode.boxX();
        return ModConfig.armorHudX >= 0 ? ModConfig.armorHudX : defaultX(scaledWidth);
    }

    public static int effectiveY(int scaledHeight) {
        if (armorHudMode()) return ArmorHudMode.boxY();
        return ModConfig.armorHudY >= 0 ? ModConfig.armorHudY : defaultY(scaledHeight);
    }

    public static void render(DrawContext ctx, MinecraftClient client) {
        if (client.player == null || client.options.hudHidden) return;
        if (armorHudMode()) { ArmorHudMode.render(ctx, client); return; }

        boolean row = horizontal();
        float k = sc();
        int iconX = Math.round(effectiveX(ctx.getScaledWindowWidth()) / k);
        int top = Math.round(effectiveY(ctx.getScaledWindowHeight()) / k);
        Draw.push(ctx, k);

        for (int i = 0; i < slots(); i++) {
            ItemStack stack = client.player.getEquippedStack(SLOTS[i]);
            if (stack.isEmpty()) continue;

            int along = i * ROW_HEIGHT + (i >= FIRST_HAND_INDEX ? HANDS_GAP : 0);
            int x = row ? iconX + along : iconX;
            int y = row ? top : top + along;
            ctx.drawItem(stack, x, y);
            if (s("overlay").b) ctx.drawStackOverlay(client.textRenderer, stack, x, y);

            if (s("durability").b && stack.isDamageable()) {
                int max = stack.getMaxDamage();
                int remaining = max - stack.getDamage();
                float fraction = max > 0 ? (float) remaining / max : 1.0f;
                float low = (float) s("low_threshold").n / 100f;
                int color = s("dynamic_color").b
                        ? (fraction > Math.min(1f, low * 2) ? 0xFF55FF55 : (fraction > low ? 0xFFFFFF55 : 0xFFFF5555))
                        : s("text_color").color;

                String text = s("percent").b ? Math.round(fraction * 100) + "%" : String.valueOf(remaining);
                int textWidth = Draw.width(client, text);
                if (row) Draw.text(ctx, client, text, x + (ICON_SIZE - textWidth) / 2, y + ICON_SIZE + 2, color, s("shadow").b);
                else Draw.text(ctx, client, text, x - 4 - textWidth, y + 4, color, s("shadow").b);
            }
        }
        Draw.pop(ctx);
    }
}
