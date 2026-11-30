package com.blairdash.blueclient.features;

import net.minecraft.client.Minecraft;
import com.blairdash.blueclient.ModConfig;

/** Nick Hider: swaps the player's own name for the configured one in scoreboard, tab list and disconnect text. */
public final class NickHide {
    private NickHide() {}

    public static boolean on() {
        for (ExtraMods.Mod m : ExtraMods.ALL) if (m.id.equals("nick_hider")) return m.enabled();
        return false;
    }

    public static String apply(String text) {
        if (text == null || !on()) return text;
        Minecraft c = Minecraft.getMinecraft();
        if (c == null || c.getSession() == null) return text;
        String name = c.getSession().getUsername();
        if (name == null || name.isEmpty() || !text.contains(name)) return text;
        String to = ModConfig.nickHiderName == null || ModConfig.nickHiderName.trim().isEmpty() ? "You" : ModConfig.nickHiderName;
        return text.replace(name, to);
    }
}
