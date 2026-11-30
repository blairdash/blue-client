package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.ModConfig;
import com.blairdash.blueclient.features.HitboxOptions;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.state.EntityHitbox;
import net.minecraft.client.render.entity.state.EntityHitboxAndView;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.7 draws hitboxes from a prebuilt EntityHitbox list. HitboxEntityTrackMixin remembers which entity is being
 * rendered, so the Blue Client hitbox options (visibility per type, colors, eye line, enemy tint) can apply here too.
 * Line thickness and the look vector keep their vanilla look on this version.
 */
@Mixin(EntityRenderDispatcher.class)
public class HitboxOptionsMixin {
    @Inject(method = "renderHitboxes(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/client/render/entity/state/EntityHitboxAndView;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at = @At("HEAD"), cancellable = true)
    private void blue$hitboxVisible(MatrixStack matrices, EntityRenderState state, EntityHitboxAndView hitbox, VertexConsumerProvider provider, CallbackInfo ci) {
        if (ModConfig.hitboxesEnabled && com.blairdash.blueclient.features.HitboxCurrent.entity != null && !HitboxOptions.visible(com.blairdash.blueclient.features.HitboxCurrent.entity)) ci.cancel();
    }

    @Inject(method = "renderHitbox(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/client/render/entity/state/EntityHitbox;)V",
            at = @At("HEAD"), cancellable = true)
    private static void blue$eyeLine(MatrixStack matrices, VertexConsumer lines, EntityHitbox box, CallbackInfo ci) {
        if (ModConfig.hitboxesEnabled && !HitboxOptions.eyeLine() && box.red() == 1f && box.green() == 0f && box.blue() == 0f) ci.cancel();
    }

    @ModifyVariable(method = "renderHitbox(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/client/render/entity/state/EntityHitbox;)V",
            at = @At("HEAD"), argsOnly = true)
    private static EntityHitbox blue$hitboxColor(EntityHitbox box) {
        if (!ModConfig.hitboxesEnabled || com.blairdash.blueclient.features.HitboxCurrent.entity == null) return box;
        if (box.red() != 1f || box.green() != 1f || box.blue() != 1f) return box; // only the main white box is recolored
        int c = HitboxOptions.color(com.blairdash.blueclient.features.HitboxCurrent.entity);
        return new EntityHitbox(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1(), box.offsetX(), box.offsetY(), box.offsetZ(),
                ((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
    }
}