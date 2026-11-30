package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.features.OfCapes;
import com.blairdash.blueclient.mods.BlueMod;
import com.blairdash.blueclient.mods.VisualMods;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps the local player's cape for a Blue Client cosmetic cape, and shows OptiFine capes on players that have one. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class CapeMixin {
    private static final AssetInfo.TextureAssetInfo LIGHT = new AssetInfo.TextureAssetInfo(Identifier.of("clientmod", "cape/cape_light"));
    private static final AssetInfo.TextureAssetInfo BLUE = new AssetInfo.TextureAssetInfo(Identifier.of("clientmod", "cape/cape_blue"));
    private static final AssetInfo.TextureAssetInfo DARK = new AssetInfo.TextureAssetInfo(Identifier.of("clientmod", "cape/cape_dark"));

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void clientmod$cape(CallbackInfoReturnable<SkinTextures> cir) {
        BlueMod m = VisualMods.active("cosmetics");
        if (m == null) return;
        AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
        MinecraftClient mc = MinecraftClient.getInstance();
        AssetInfo.TextureAsset cape = null;
        if (mc.player != null && self == mc.player) {
            int i = m.setting("cape").idx;
            if (i != 0) cape = i == 1 ? LIGHT : i == 2 ? DARK : BLUE;
        }
        if (cape == null && m.setting("of").b) cape = OfCapes.get(self.getGameProfile().name());
        if (cape == null) return;
        SkinTextures s = cir.getReturnValue();
        cir.setReturnValue(new SkinTextures(s.body(), cape, s.elytra(), s.model(), s.secure()));
    }
}
