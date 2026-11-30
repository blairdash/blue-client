package com.blairdash.blueclient.mods;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

/** Modifier key state (1.21.9+ reads the keys straight from the window). */
public final class Keys {
    private Keys() { }
    private static boolean down(int a, int b) {
        var w = MinecraftClient.getInstance().getWindow();
        return InputUtil.isKeyPressed(w, a) || InputUtil.isKeyPressed(w, b);
    }
    public static boolean shift() { return down(InputUtil.GLFW_KEY_LEFT_SHIFT, InputUtil.GLFW_KEY_RIGHT_SHIFT); }
    public static boolean alt() { return down(InputUtil.GLFW_KEY_LEFT_ALT, InputUtil.GLFW_KEY_RIGHT_ALT); }
    public static boolean held(net.minecraft.client.option.KeyBinding kb) {
        if (kb == null || kb.isUnbound()) return false;
        int code = InputUtil.fromTranslationKey(kb.getBoundKeyTranslationKey()).getCode();
        return InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), code);
    }
}
