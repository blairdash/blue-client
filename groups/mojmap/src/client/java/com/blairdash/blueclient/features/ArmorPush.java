package com.blairdash.blueclient.features;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shifts a HUD element down/up while it is drawn (Armor HUD mode pushing boss bars / effects / subtitles). */
public final class ArmorPush {
    private ArmorPush() { }
    private static final boolean[] OPEN = new boolean[3];
    public static final int BOSS = 0, EFFECTS = 1, SUBS = 2;

    public static void begin(int kind, GuiGraphicsExtractor c, int dy) {
        if (dy == 0) { OPEN[kind] = false; return; }
        c.pose().pushMatrix();
        c.pose().translate(0f, (float) dy);
        OPEN[kind] = true;
    }

    public static void end(int kind, GuiGraphicsExtractor c) {
        if (!OPEN[kind]) return;
        OPEN[kind] = false;
        c.pose().popMatrix();
    }
}