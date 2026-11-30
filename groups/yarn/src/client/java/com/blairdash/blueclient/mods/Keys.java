package com.blairdash.blueclient.mods;
/** Modifier key state (the API for it moved in 1.21.9, so every version family has its own copy of this file). */
public final class Keys {
    private Keys() { }
    public static boolean shift() { return net.minecraft.client.gui.screen.Screen.hasShiftDown(); }
    public static boolean alt() { return net.minecraft.client.gui.screen.Screen.hasAltDown(); }
    /** True while the key currently bound to this key binding is held (works inside screens, unlike KeyBinding.isPressed). */
    public static boolean held(net.minecraft.client.option.KeyBinding kb) {
        if (kb == null || kb.isUnbound()) return false;
        int code = net.minecraft.client.util.InputUtil.fromTranslationKey(kb.getBoundKeyTranslationKey()).getCode();
        return net.minecraft.client.util.InputUtil.isKeyPressed(net.minecraft.client.MinecraftClient.getInstance().getWindow().getHandle(), code);
    }
}
