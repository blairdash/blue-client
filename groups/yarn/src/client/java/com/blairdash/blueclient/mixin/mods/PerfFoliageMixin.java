package com.blairdash.blueclient.mixin.mods;

import com.blairdash.blueclient.mods.PerfFlags;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FPS Boost: leaves, grass and flowers are not meshed when "Hide foliage" is on (visual only; collision is untouched). */
@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class PerfFoliageMixin {
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true, require = 0)
    private void blue$foliage(CallbackInfoReturnable<BlockRenderType> cir) {
        if (PerfFlags.hideFoliage && PerfFlags.foliage.contains(((AbstractBlock.AbstractBlockState) (Object) this).getBlock())) cir.setReturnValue(BlockRenderType.INVISIBLE);
    }
}
