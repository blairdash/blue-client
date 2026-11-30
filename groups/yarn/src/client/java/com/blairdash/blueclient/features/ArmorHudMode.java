package com.blairdash.blueclient.features;

import com.blairdash.blueclient.mods.LegacyOptions;
import com.blairdash.blueclient.mods.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * "Armor HUD" mode: a port of the standalone armor-hud mod (anchors, hotbar-style slots, vertical layout, durability
 * text, low durability warnings, break sound ...) without its ukulib dependency. All its options live in the Armor HUD
 * settings of Blue Client while this mode is selected.
 */
public final class ArmorHudMode {
    private ArmorHudMode() { }

    private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
    private static final EquipmentSlot[] ALL = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND };

    static final int STEP = 20, SIZE = 22, HOTBAR_OFFSET = 98, OFFHAND_OFFSET = 29, ATTACK_INDICATOR_OFFSET = 23, WARNING_SIZE = 8;

    private static final Random RANDOM = new Random();
    private static final ItemStack[] last = new ItemStack[ALL.length];
    private static long lastTick = -1;

    public static boolean supported() { return true; }
    public static boolean active() { return o("mode").idx == 1; }

    private static Setting o(String id) { return LegacyOptions.s("armor_opts", id); }

    // choice indices follow the order the options are declared in
    private static final int TOP_CENTER = 0, TOP = 1, VERT_CENTER = 2, BOTTOM = 3, HOTBAR_ANCHOR = 4;
    private static int anchor() { return o("a_anchor").idx; }
    private static boolean right() { return o("a_side").idx == 1; }
    private static boolean vertical() { return o("a_orient").idx == 1; }
    private static boolean topAnchor() { return anchor() == TOP || anchor() == TOP_CENTER; }
    private static int duraMode() { return o("a_dura").idx; } // 0 bar, 1 numeric, 2 percentage

    private static PlayerEntity cameraPlayer(MinecraftClient c) {
        return c.getCameraEntity() instanceof PlayerEntity p ? p : null;
    }

    private static List<ItemStack> armorItems(PlayerEntity p) {
        List<ItemStack> all = new ArrayList<>();
        for (EquipmentSlot s : ARMOR) all.add(p.getEquippedStack(s));
        List<ItemStack> out;
        switch (o("a_shown").idx) {
            case 0: out = all; break;
            case 1: out = all.stream().allMatch(ItemStack::isEmpty) ? new ArrayList<>() : all; break;
            case 3: out = new ArrayList<>(); for (ItemStack s : all) if (shouldWarn(s)) out.add(s); break;
            default: out = new ArrayList<>(); for (ItemStack s : all) if (!s.isEmpty()) out.add(s);
        }
        if (o("a_reversed").b) { out = new ArrayList<>(out); java.util.Collections.reverse(out); }
        return out;
    }

    static boolean shouldWarn(ItemStack s) {
        if (s.isEmpty() || !s.isDamageable()) return false;
        int dmg = s.getDamage(), max = s.getMaxDamage();
        double pct = 1.0 - (double) dmg / max;
        return pct <= o("a_minpct").n / 100.0 || max - dmg <= (int) o("a_minval").n;
    }

    private static String duraText(ItemStack s) {
        if (duraMode() == 1) return String.valueOf(s.getMaxDamage() - s.getDamage());
        if (s.getDamage() == 0) return "";
        double pct = 1 - (double) s.getDamage() / s.getMaxDamage();
        return (int) Math.floor(pct * 100) + "%";
    }

    /** Widget box without the warning icon / durability text: {x, y, w, h}, or null when nothing is shown. */
    private static int[] rect(int sw, int sh, PlayerEntity p, MinecraftClient c) {
        List<ItemStack> items = armorItems(p);
        if (items.isEmpty()) return null;
        boolean hotbar = anchor() == HOTBAR_ANCHOR;
        boolean left = !right();
        int sideMul, sideOffMul;
        if ((hotbar && left) || (!hotbar && !left)) { sideMul = -1; sideOffMul = -1; } else { sideMul = 1; sideOffMul = 0; }

        boolean sameArm = p.getMainArm() == (left ? Arm.LEFT : Arm.RIGHT);
        int added;
        switch (o("a_offhand").idx) {
            case 0: added = 0; break;
            case 2: added = sameArm ? ATTACK_INDICATOR_OFFSET : OFFHAND_OFFSET; break;
            default:
                added = 0;
                if (sameArm) {
                    if (c.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR && p.getAttackCooldownProgress(0) < 1) added = ATTACK_INDICATOR_OFFSET;
                } else if (!p.getOffHandStack().isEmpty()) added = OFFHAND_OFFSET;
        }

        int tex = SIZE + (items.size() - 1) * STEP;
        int w = vertical() ? SIZE : tex, h = vertical() ? tex : SIZE;
        int offX = (int) o("a_offx").n, offY = (int) o("a_offy").n;
        int x = offX * sideMul;
        switch (anchor()) {
            case TOP_CENTER: x += (sw - w) / 2; break;
            case HOTBAR_ANCHOR: x += sw / 2 + (HOTBAR_OFFSET + added) * sideMul + w * sideOffMul; break;
            default: x += (w - sw) * sideOffMul;
        }
        int y;
        switch (anchor()) {
            case TOP: case TOP_CENTER: y = offY; break;
            case VERT_CENTER: y = (sh - h) / 2 + offY; break;
            default: y = sh - h - offY;
        }
        return new int[] { x, y, w, h };
    }

    // ---- layout editor box ----
    private static int[] box() {
        MinecraftClient c = MinecraftClient.getInstance();
        PlayerEntity p = c.player;
        if (p == null) return new int[] { 0, 0, SIZE, SIZE };
        int[] r = rect(c.getWindow().getScaledWidth(), c.getWindow().getScaledHeight(), p, c);
        return r == null ? new int[] { 0, 0, SIZE, SIZE } : r;
    }
    public static int boxX() { return box()[0]; }
    public static int boxY() { return box()[1]; }
    public static int boxW() { return box()[2]; }
    public static int boxH() { return box()[3]; }

    // ---- push other HUD elements out of the way (boss bars / status effects / subtitles) ----
    private static int[] liveBox() {
        MinecraftClient c = MinecraftClient.getInstance();
        PlayerEntity p = cameraPlayer(c);
        if (p == null || !active()) return null;
        return rect(c.getWindow().getScaledWidth(), c.getWindow().getScaledHeight(), p, c);
    }
    public static int pushBossBars() { int[] r = liveBox(); return r != null && o("a_pushboss").b && anchor() == TOP_CENTER ? r[1] + r[3] : 0; }
    public static int pushEffects() { int[] r = liveBox(); return r != null && o("a_pushfx").b && anchor() == TOP && right() ? r[1] + r[3] : 0; }
    public static int pushSubtitles() { int[] r = liveBox(); return r != null && o("a_pushsub").b && anchor() == BOTTOM && right() ? Math.max(r[3] - 25, 0) : 0; }

    // ---- rendering ----
    public static void render(DrawContext g, MinecraftClient c) {
        PlayerEntity p = cameraPlayer(c);
        if (p == null) return;
        tickSound(c, p);
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        TextRenderer font = c.textRenderer;

        int[] rc = rect(sw, sh, p, c);
        if (rc != null) drawWidget(g, c, font, p, rc);
        drawHands(g, c, font, p, sw, sh);
    }

    private static void drawWidget(DrawContext g, MinecraftClient c, TextRenderer font, PlayerEntity p, int[] rc) {
        List<ItemStack> items = armorItems(p);
        int tex = SIZE + (items.size() - 1) * STEP;
        int style = o("a_style").idx; // 0 hotbar, 1 rounded corners, 2 rounded, 3 none

        ArmorGfx.begin(g, rc[0], rc[1], vertical(), SIZE);
        switch (style) {
            case 0 -> {
                ArmorGfx.hotbar(g, 0, 0, 0, 0, tex - 3, SIZE);
                ArmorGfx.hotbar(g, 182 - 3, 0, tex - 3, 0, 3, SIZE);
            }
            case 1 -> {
                if (items.size() > 1) {
                    ArmorGfx.offhand(g, 0, 1, 0, 0, 3, SIZE);
                    ArmorGfx.hotbar(g, 3, 0, 3, 0, tex - 6, SIZE);
                    ArmorGfx.offhand(g, SIZE - 3, 1, tex - 3, 0, 3, SIZE);
                } else {
                    ArmorGfx.offhand(g, 0, 1, 0, 0, SIZE, SIZE);
                }
            }
            case 2 -> {
                if (items.size() > 1) {
                    int border = (SIZE - STEP) / 2;
                    ArmorGfx.offhand(g, 0, 1, 0, 0, SIZE - border, SIZE);
                    for (int i = 1; i < items.size() - 1; i++)
                        ArmorGfx.offhand(g, border, 1, border + i * STEP, 0, STEP, SIZE);
                    ArmorGfx.offhand(g, 1, 1, tex - STEP - border, 0, SIZE - border, SIZE);
                } else {
                    ArmorGfx.offhand(g, 0, 1, 0, 0, SIZE, SIZE);
                }
            }
            default -> { }
        }
        ArmorGfx.end(g);

        boolean emptyIcons = o("a_icons").b && (o("a_shown").idx == 0 || o("a_shown").idx == 1);
        boolean rev = o("a_reversed").b;
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int x = rc[0], y = rc[1];
            if (vertical()) y += STEP * i; else x += STEP * i;

            if (emptyIcons && stack.isEmpty()) {
                int slot = rev ? 3 - i : i;
                ArmorGfx.emptyIcon(g, slot, x + 3, y + 3);
            }
            g.drawItem(stack, x + 3, y + 3);
            ArmorGfx.overlay(g, font, stack, x + 3, y + 3);

            // durability text and warning go on the side away from the hotbar
            boolean extrasRight = anchor() == HOTBAR_ANCHOR ? right() : !right();
            if (topAnchor() && !vertical()) y += SIZE;
            else if (extrasRight && vertical()) x += SIZE;

            if (duraMode() != 0 && !stack.isEmpty() && stack.isDamageable()) {
                String t = duraText(stack);
                int th = font.fontHeight;
                int col = 0xFF000000 | stack.getItemBarColor();
                if (!vertical()) {
                    if (!topAnchor()) y -= th;
                    g.drawCenteredTextWithShadow(font, t, x + SIZE / 2, y, col);
                    if (topAnchor()) y += th;
                } else {
                    int tw = font.getWidth(t) + 2, ty = (SIZE - th) / 2;
                    if (!extrasRight) x -= tw;
                    g.drawText(font, t, x + 1, y + ty, col, true);
                    if (extrasRight) x += tw;
                }
            }

            if (o("a_warn").b && shouldWarn(stack)) {
                int bob = (int) o("a_bob").n;
                if (bob != 0) y += (int) (RANDOM.nextInt(bob) - Math.ceil(bob / 2f));
                if (!vertical()) {
                    if (!topAnchor()) y -= WARNING_SIZE + 2;
                    ArmorGfx.warn(g, x + (SIZE - WARNING_SIZE) / 2, y + 1);
                } else {
                    if (!extrasRight) x -= WARNING_SIZE + 2;
                    ArmorGfx.warn(g, x + 1, y + (SIZE - WARNING_SIZE) / 2);
                }
            }
        }
    }

    /** Offhand and main hand durability sit by the hotbar, whether or not the armor widget has anything to show. */
    private static void drawHands(DrawContext g, MinecraftClient c, TextRenderer font, PlayerEntity p, int sw, int sh) {
        ItemStack off = p.getOffHandStack();
        if (off.isDamageable() && o("a_offdura").b) {
            int x = p.getMainArm() == Arm.RIGHT ? sw / 2 - 91 - 29 : sw / 2 + 91 + 7;
            int y = sh - SIZE;
            if (duraMode() != 0) {
                y -= font.fontHeight;
                g.drawCenteredTextWithShadow(font, duraText(off), x + SIZE / 2, y, 0xFF000000 | off.getItemBarColor());
            }
            if (o("a_warn").b && shouldWarn(off)) {
                int bob = (int) o("a_bob").n;
                if (bob != 0) y += (int) (RANDOM.nextInt(bob) - Math.ceil(bob / 2f));
                y -= WARNING_SIZE + 2;
                ArmorGfx.warn(g, x + (SIZE - WARNING_SIZE) / 2, y + 1);
            }
        }
        ItemStack main = p.getMainHandStack();
        if (main.isDamageable() && o("a_maindura").b && duraMode() != 0) {
            int x = sw / 2 - 91 + ArmorGfx.selected(p) * 20 + SIZE / 2;
            int y = sh - SIZE - 1;
            String t = duraText(main);
            int tx = x - font.getWidth(t) / 2;
            int black = 0xFF000000;
            g.drawText(font, t, tx + 1, y, black, false);
            g.drawText(font, t, tx - 1, y, black, false);
            g.drawText(font, t, tx, y + 1, black, false);
            g.drawText(font, t, tx, y - 1, black, false);
            g.drawText(font, t, tx, y, 0xFF000000 | main.getItemBarColor(), false);
        }
    }

    /** Plays a sound once per game tick when a worn or held item just dropped into the warning range. */
    private static void tickSound(MinecraftClient c, PlayerEntity p) {
        if (c.world == null) return;
        long now = c.world.getTime();
        if (now == lastTick) return;
        lastTick = now;
        boolean play = false;
        for (int i = 0; i < ALL.length; i++) {
            EquipmentSlot slot = ALL[i];
            ItemStack cur = p.getEquippedStack(slot);
            ItemStack prev = last[i] == null ? ItemStack.EMPTY : last[i];
            last[i] = cur.copy();
            boolean changed = prev.getDamage() != cur.getDamage() && shouldWarn(cur);
            boolean mainDifferent = slot == EquipmentSlot.MAINHAND && !prev.isOf(cur.getItem());
            boolean armor = slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND;
            boolean handWanted = (slot == EquipmentSlot.MAINHAND && o("a_maindura").b) || (slot == EquipmentSlot.OFFHAND && o("a_offdura").b);
            if (changed && !mainDifferent && (armor || handWanted)) play = true;
        }
        if (play && o("a_sound").b) ArmorGfx.breakSound(c);
    }
}


