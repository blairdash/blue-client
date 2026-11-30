package com.blairdash.blueclient.mixin.mods;

import com.blairdash.blueclient.mods.BlueMod;
import com.blairdash.blueclient.mods.VisualMods;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Nick Hider: "Disconnected" / "Kicked" screens (ban and kick reasons often print the player's name). */
@Mixin(DisconnectedScreen.class)
public class NickHiderDisconnectMixin {
    @ModifyArg(method = "init",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/MultilineTextWidget;<init>(Lnet/minecraft/text/Text;Lnet/minecraft/client/font/TextRenderer;)V"),
            index = 0, require = 0)
    private Text blue$nickDisconnect(Text reason) {
        BlueMod m = VisualMods.active("nick_hider");
        return m == null ? reason : ((VisualMods.NickHiderAccess) m).apply(reason, 3);
    }
}
