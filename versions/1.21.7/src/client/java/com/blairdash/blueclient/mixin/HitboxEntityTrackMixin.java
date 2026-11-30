package com.blairdash.blueclient.mixin;

import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.21.7 renders each entity right after building its render state, so this is the entity whose hitbox is being drawn. */
@Mixin(EntityRenderer.class)
public class HitboxEntityTrackMixin {
    @Inject(method = "getAndUpdateRenderState", at = @At("HEAD"))
    private void blue$track(Entity entity, float tickDelta, CallbackInfoReturnable<?> cir) { com.blairdash.blueclient.features.HitboxCurrent.entity = entity; }
}