package com.blairdash.blueclient.features;

import com.blairdash.blueclient.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Shows helmet, chestplate, leggings, boots, then (after a small gap) the held item, each with its icon and durability.
 * X/Y is the top-left of the item icons; -1 = bottom-right.
 *
 * Two modes: "Blue Client" (this layout, optionally horizontal) and "Armor HUD" (a port of the standalone armor-hud mod:
 * anchors, hotbar-style slots, vertical layout, durability text, low durability warnings...). The Armor HUD mode leaves out
 * what 1.8.9 can't do: there is no off-hand slot or attack indicator before 1.9, and the rounded slot sprites don't exist.
 */
public class ArmorHud {
    // InventoryPlayer.armorInventory index order: 0=boots, 1=leggings, 2=chestplate, 3=helmet; displayed helmet-first.
    private static final int[] ARMOR_SLOTS = { 3, 2, 1, 0 };
    private static final int ROW_HEIGHT = 18, ICON_SIZE = 16, HANDS_GAP = 6, MARGIN = 4, ROW_COUNT = ARMOR_SLOTS.length + 1, TEXT_ROW = 10;
    private static final int VERTICAL_TEXT_LEFT = 36;

    // Armor HUD mode constants (same numbers as the standalone mod)
    private static final int STEP = 20, SIZE = 22, HOTBAR_OFFSET = 98, WARNING_SIZE = 8;
    private static final int TOP_CENTER = 0, TOP = 1, VERT_CENTER = 2, BOTTOM = 3, HOTBAR_ANCHOR = 4;
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    private static final ResourceLocation WARN = new ResourceLocation("blueclient", "textures/gui/armorhud_warn.png");
    private static final ResourceLocation[] EMPTY_ICONS = {
            new ResourceLocation("textures/items/empty_armor_slot_helmet.png"), new ResourceLocation("textures/items/empty_armor_slot_chestplate.png"),
            new ResourceLocation("textures/items/empty_armor_slot_leggings.png"), new ResourceLocation("textures/items/empty_armor_slot_boots.png") };
    private static final Random RANDOM = new Random();
    private static final Gui GUI = new Gui();

    // ---- options (stored in ModConfig.armorOpts) ----
    private static final Map<String, Integer> DEF = new HashMap<String, Integer>();
    static {
        DEF.put("mode", 0); DEF.put("horizontal", 0); DEF.put("hands", 1); DEF.put("durability", 1);
        DEF.put("a_anchor", HOTBAR_ANCHOR); DEF.put("a_side", 0); DEF.put("a_offx", 0); DEF.put("a_offy", 0);
        DEF.put("a_style", 0); DEF.put("a_orient", 0); DEF.put("a_shown", 2); DEF.put("a_dura", 0); DEF.put("a_maindura", 0);
        DEF.put("a_reversed", 0); DEF.put("a_icons", 1); DEF.put("a_warn", 1); DEF.put("a_sound", 1);
        DEF.put("a_minval", 20); DEF.put("a_minpct", 10); DEF.put("a_bob", 3);
    }
    public static int opt(String key) { Integer v = ModConfig.armorOpts.get(key); return v != null ? v : DEF.get(key); }
    public static void setOpt(String key, int v) { ModConfig.armorOpts.put(key, v); }
    public static int def(String key) { return DEF.get(key); }

    public static boolean armorHudMode() { return opt("mode") == 1; }
    private static boolean horizontal() { return opt("horizontal") == 1; }
    private static boolean hands() { return opt("hands") == 1; }
    private static int slots() { return hands() ? ROW_COUNT : ROW_COUNT - 1; }

    // ---- sizes (editor box / defaults) ----
    private static int rawLength() { return (slots() - 1) * ROW_HEIGHT + (hands() ? HANDS_GAP : 0) + ICON_SIZE; }

    public static int contentHeight() {
        if (armorHudMode()) return box()[3];
        return horizontal() ? ICON_SIZE + (opt("durability") == 1 ? TEXT_ROW : 0) : rawLength();
    }
    public static int contentWidth() {
        if (armorHudMode()) return box()[2];
        return horizontal() ? rawLength() : ICON_SIZE;
    }
    public static int layoutLeft() { return armorHudMode() || horizontal() ? 0 : VERTICAL_TEXT_LEFT; }
    public static int layoutWidth() { return armorHudMode() ? box()[2] : horizontal() ? contentWidth() : VERTICAL_TEXT_LEFT + ICON_SIZE; }

    private static int defaultX(int scaledWidth) { return scaledWidth - contentWidth() - MARGIN - 2; }
    private static int defaultY(int scaledHeight) { return scaledHeight - MARGIN - contentHeight(); }

    public static int effectiveX(int scaledWidth) {
        if (armorHudMode()) return box()[0];
        return ModConfig.armorHudX >= 0 ? ModConfig.armorHudX : defaultX(scaledWidth);
    }
    public static int effectiveY(int scaledHeight) {
        if (armorHudMode()) return box()[1];
        return ModConfig.armorHudY >= 0 ? ModConfig.armorHudY : defaultY(scaledHeight);
    }

    // ---- Armor HUD mode helpers ----
    private static boolean vertical() { return opt("a_orient") == 1; }
    private static boolean right() { return opt("a_side") == 1; }
    private static boolean topAnchor() { return opt("a_anchor") == TOP || opt("a_anchor") == TOP_CENTER; }

    static boolean shouldWarn(ItemStack s) {
        if (s == null || !s.isItemStackDamageable()) return false;
        int dmg = s.getItemDamage(), max = s.getMaxDamage();
        if (max <= 0) return false;
        double pct = 1.0 - (double) dmg / max;
        return pct <= opt("a_minpct") / 100.0 || max - dmg <= opt("a_minval");
    }

    /** The armor shown by the widget, helmet first (reversed on request), honoring "show widget". Empty slots are null. */
    private static List<ItemStack> armorItems(EntityPlayer p) {
        List<ItemStack> all = new ArrayList<ItemStack>();
        for (int slot : ARMOR_SLOTS) all.add(p.inventory.armorInventory[slot]);
        List<ItemStack> out = new ArrayList<ItemStack>();
        switch (opt("a_shown")) {
            case 0: out.addAll(all); break;
            case 1: { boolean any = false; for (ItemStack s : all) if (s != null) any = true; if (any) out.addAll(all); break; }
            case 3: for (ItemStack s : all) if (shouldWarn(s)) out.add(s); break;
            default: for (ItemStack s : all) if (s != null) out.add(s);
        }
        if (opt("a_reversed") == 1) java.util.Collections.reverse(out);
        return out;
    }

    private static String duraText(ItemStack s) {
        if (opt("a_dura") == 1) return String.valueOf(s.getMaxDamage() - s.getItemDamage());
        if (s.getItemDamage() == 0) return "";
        double pct = 1 - (double) s.getItemDamage() / s.getMaxDamage();
        return (int) Math.floor(pct * 100) + "%";
    }

    private static int barColor(ItemStack s) {
        float f = Math.max(0f, 1f - (float) s.getItemDamage() / Math.max(1, s.getMaxDamage()));
        return 0xFF000000 | (Color.HSBtoRGB(f / 3.0F, 1.0F, 1.0F) & 0xFFFFFF);
    }

    /** {x, y, w, h} of the armor widget, or null when nothing is shown. */
    private static int[] rect(int sw, int sh, EntityPlayer p) {
        List<ItemStack> items = armorItems(p);
        if (items.isEmpty()) return null;
        boolean hotbar = opt("a_anchor") == HOTBAR_ANCHOR, left = !right();
        int sideMul, sideOffMul;
        if ((hotbar && left) || (!hotbar && !left)) { sideMul = -1; sideOffMul = -1; } else { sideMul = 1; sideOffMul = 0; }
        int tex = SIZE + (items.size() - 1) * STEP;
        int w = vertical() ? SIZE : tex, h = vertical() ? tex : SIZE;
        int x = opt("a_offx") * sideMul;
        switch (opt("a_anchor")) {
            case TOP_CENTER: x += (sw - w) / 2; break;
            case HOTBAR_ANCHOR: x += sw / 2 + HOTBAR_OFFSET * sideMul + w * sideOffMul; break;
            default: x += (w - sw) * sideOffMul;
        }
        int y;
        switch (opt("a_anchor")) {
            case TOP: case TOP_CENTER: y = opt("a_offy"); break;
            case VERT_CENTER: y = (sh - h) / 2 + opt("a_offy"); break;
            default: y = sh - h - opt("a_offy");
        }
        return new int[] { x, y, w, h };
    }

    private static int[] box() {
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
        int[] r = mc.thePlayer == null ? null : rect(sr.getScaledWidth(), sr.getScaledHeight(), mc.thePlayer);
        return r == null ? new int[] { 0, 0, SIZE, SIZE } : r;
    }

    // ---- rendering ----
    @SubscribeEvent
    public void onRenderPost(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!ModConfig.armorHudEnabled) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.hideGUI) return;
        if (armorHudMode()) { renderArmorHudMode(mc, event.resolution.getScaledWidth(), event.resolution.getScaledHeight()); return; }

        boolean row = horizontal();
        int iconX = effectiveX(event.resolution.getScaledWidth());
        int top = effectiveY(event.resolution.getScaledHeight());
        int n = slots();
        for (int i = 0; i < n; i++) {
            ItemStack stack = i < ARMOR_SLOTS.length ? mc.thePlayer.inventory.armorInventory[ARMOR_SLOTS[i]] : mc.thePlayer.inventory.getCurrentItem();
            int along = i * ROW_HEIGHT + (i >= ARMOR_SLOTS.length ? HANDS_GAP : 0);
            drawSlot(mc, stack, row ? iconX + along : iconX, row ? top : top + along, row);
        }
    }

    private static void drawSlot(Minecraft mc, ItemStack stack, int x, int y, boolean row) {
        if (stack == null) return;
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        if (stack.isItemStackDamageable() && opt("durability") == 1) {
            int max = stack.getMaxDamage();
            int remaining = max - stack.getItemDamage();
            float fraction = max > 0 ? (float) remaining / max : 1.0f;
            int color = fraction > 0.5f ? 0xFF55FF55 : (fraction > 0.25f ? 0xFFFFFF55 : 0xFFFF5555);
            String text = String.valueOf(remaining);
            int textWidth = mc.fontRendererObj.getStringWidth(text);
            if (row) mc.fontRendererObj.drawStringWithShadow(text, x + (ICON_SIZE - textWidth) / 2, y + ICON_SIZE + 2, color);
            else mc.fontRendererObj.drawStringWithShadow(text, x - 4 - textWidth, y + 4, color);
        }
    }

    private static void renderArmorHudMode(Minecraft mc, int sw, int sh) {
        EntityPlayer p = mc.thePlayer;
        FontRenderer font = mc.fontRendererObj;
        tickSound(p);
        int[] rc = rect(sw, sh, p);
        if (rc != null) {
            List<ItemStack> items = armorItems(p);
            int tex = SIZE + (items.size() - 1) * STEP;
            GlStateManager.enableBlend();
            GlStateManager.color(1f, 1f, 1f, 1f);
            if (opt("a_style") == 0) { // hotbar-style strip, taken from the vanilla hotbar texture
                GlStateManager.pushMatrix();
                GlStateManager.translate(rc[0], rc[1], 0);
                if (vertical()) { GlStateManager.rotate(90f, 0f, 0f, 1f); GlStateManager.translate(0, -SIZE, 0); }
                mc.getTextureManager().bindTexture(WIDGETS);
                GUI.drawTexturedModalRect(0, 0, 0, 0, tex - 3, SIZE);
                GUI.drawTexturedModalRect(tex - 3, 0, 182 - 3, 0, 3, SIZE);
                GlStateManager.popMatrix();
            }
            boolean emptyIcons = opt("a_icons") == 1 && (opt("a_shown") == 0 || opt("a_shown") == 1);
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                int x = rc[0], y = rc[1];
                if (vertical()) y += STEP * i; else x += STEP * i;
                if (emptyIcons && stack == null) {
                    int slot = opt("a_reversed") == 1 ? 3 - i : i;
                    GlStateManager.color(1f, 1f, 1f, 1f);
                    mc.getTextureManager().bindTexture(EMPTY_ICONS[slot]);
                    Gui.drawModalRectWithCustomSizedTexture(x + 3, y + 3, 0, 0, 16, 16, 16, 16);
                }
                if (stack != null) {
                    mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x + 3, y + 3);
                    mc.getRenderItem().renderItemOverlays(font, stack, x + 3, y + 3);
                }
                boolean extrasRight = opt("a_anchor") == HOTBAR_ANCHOR ? right() : !right();
                if (topAnchor() && !vertical()) y += SIZE;
                else if (extrasRight && vertical()) x += SIZE;

                if (opt("a_dura") != 0 && stack != null && stack.isItemStackDamageable()) {
                    String t = duraText(stack);
                    int th = font.FONT_HEIGHT, col = barColor(stack);
                    if (!vertical()) {
                        if (!topAnchor()) y -= th;
                        font.drawStringWithShadow(t, x + SIZE / 2 - font.getStringWidth(t) / 2, y, col);
                        if (topAnchor()) y += th;
                    } else {
                        int tw = font.getStringWidth(t) + 2, ty = (SIZE - th) / 2;
                        if (!extrasRight) x -= tw;
                        font.drawStringWithShadow(t, x + 1, y + ty, col);
                        if (extrasRight) x += tw;
                    }
                }
                if (opt("a_warn") == 1 && shouldWarn(stack)) {
                    int bob = opt("a_bob");
                    if (bob != 0) y += (int) (RANDOM.nextInt(bob) - Math.ceil(bob / 2f));
                    GlStateManager.color(1f, 1f, 1f, 1f);
                    mc.getTextureManager().bindTexture(WARN);
                    if (!vertical()) {
                        if (!topAnchor()) y -= WARNING_SIZE + 2;
                        Gui.drawModalRectWithCustomSizedTexture(x + (SIZE - WARNING_SIZE) / 2, y + 1, 0, 0, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE);
                    } else {
                        if (!extrasRight) x -= WARNING_SIZE + 2;
                        Gui.drawModalRectWithCustomSizedTexture(x + 1, y + (SIZE - WARNING_SIZE) / 2, 0, 0, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE);
                    }
                }
            }
        }
        // held item durability over its hotbar slot
        ItemStack main = p.inventory.getCurrentItem();
        if (main != null && main.isItemStackDamageable() && opt("a_maindura") == 1 && opt("a_dura") != 0) {
            int x = sw / 2 - 91 + p.inventory.currentItem * 20 + SIZE / 2, y = sh - SIZE - 1;
            String t = duraText(main);
            int tx = x - font.getStringWidth(t) / 2;
            font.drawString(t, tx + 1, y, 0xFF000000); font.drawString(t, tx - 1, y, 0xFF000000);
            font.drawString(t, tx, y + 1, 0xFF000000); font.drawString(t, tx, y - 1, 0xFF000000);
            font.drawString(t, tx, y, barColor(main));
        }
    }

    // ---- break sound ----
    private static final ItemStack[] last = new ItemStack[5];
    private static long lastTick = -1;

    private static void tickSound(EntityPlayer p) {
        long now = p.worldObj.getTotalWorldTime();
        if (now == lastTick) return;
        lastTick = now;
        boolean play = false;
        for (int i = 0; i < 5; i++) {
            ItemStack cur = i < 4 ? p.inventory.armorInventory[ARMOR_SLOTS[i]] : p.inventory.getCurrentItem();
            ItemStack prev = last[i];
            last[i] = cur == null ? null : cur.copy();
            if (cur == null || prev == null) continue;
            boolean changed = prev.getItemDamage() != cur.getItemDamage() && shouldWarn(cur);
            boolean sameItem = prev.getItem() == cur.getItem();
            if (changed && sameItem && (i < 4 || opt("a_maindura") == 1)) play = true;
        }
        if (play && opt("a_sound") == 1) p.playSound("random.break", 1f, 1f);
    }
}
