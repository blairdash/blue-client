package com.blairdash.blueclient.mods;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Modifier / bound key state, read straight from the window. */
public final class Keys {
    private Keys() { }
    private static boolean down(int code) { return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code); }
    public static boolean shift() { return down(InputConstants.KEY_LSHIFT) || down(InputConstants.KEY_RSHIFT); }
    public static boolean alt() { return down(InputConstants.KEY_LALT) || down(InputConstants.KEY_RALT); }
    /** True while the key currently bound to this key mapping is held (works inside screens). */
    public static boolean held(KeyMapping kb) {
        if (kb == null || kb.isUnbound()) return false;
        return down(InputConstants.getKey(kb.saveString()).getValue());
    }
}
