package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.features.NickHide;
import net.minecraft.scoreboard.ScorePlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nick Hider on scoreboards and the tab list (both format names through here). */
@Mixin(ScorePlayerTeam.class)
public abstract class NickHiderScoreMixin {
    @Inject(method = "formatPlayerName", at = @At("RETURN"), cancellable = true)
    private static void blueclient$nick(net.minecraft.scoreboard.Team team, String name, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(NickHide.apply(cir.getReturnValue()));
    }
}
