package com.blairdash.blueclient.mixin.mods;

import com.blairdash.blueclient.mods.PerfFlags;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FPS Boost: no name tags beyond a set distance. */
@Mixin(EntityRenderer.class)
public class PerfLabelMixin {
    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true, require = 0)
    private void blue$label(EntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        double lim = PerfFlags.labelSq;
        if (lim > 0 && state.squaredDistanceToCamera > lim) ci.cancel();
    }
}
