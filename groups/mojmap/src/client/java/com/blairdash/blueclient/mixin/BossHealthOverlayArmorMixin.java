package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.features.ArmorHudMode;
import com.blairdash.blueclient.features.ArmorPush;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armor HUD mode: moves vanilla's boss bars out of the Armor HUD's way. */
@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayArmorMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void blue$in(GuiGraphicsExtractor c, CallbackInfo ci) { ArmorPush.begin(ArmorPush.BOSS, c, ArmorHudMode.pushBossBars()); }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void blue$out(GuiGraphicsExtractor c, CallbackInfo ci) { ArmorPush.end(ArmorPush.BOSS, c); }
}