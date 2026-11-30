package com.blairdash.blueclient.mixin.mods;

import com.blairdash.blueclient.mods.PerfFlags;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FPS Boost: far-away mobs and armor stands skip armor, held items and other feature layers. */
@Mixin(LivingEntityRenderer.class)
public class PerfFeaturesMixin {
    @Inject(method = "shouldRenderFeatures", at = @At("HEAD"), cancellable = true, require = 0)
    private void blue$features(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        double lim = PerfFlags.detailSq;
        if (lim > 0 && state.squaredDistanceToCamera > lim) cir.setReturnValue(false);
    }
}
