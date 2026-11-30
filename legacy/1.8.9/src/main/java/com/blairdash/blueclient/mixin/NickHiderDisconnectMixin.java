package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.features.NickHide;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Nick Hider in disconnect / kick messages. */
@Mixin(GuiDisconnected.class)
public abstract class NickHiderDisconnectMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private IChatComponent blueclient$nick(IChatComponent message) {
        if (message == null) return null;
        String f = message.getFormattedText(), r = NickHide.apply(f);
        return r.equals(f) ? message : new ChatComponentText(r);
    }
}

