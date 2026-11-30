package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.features.ArmorHudMode;
import com.blairdash.blueclient.features.ArmorPush;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armor HUD mode: moves vanilla's subtitles out of the Armor HUD's way. */
@Mixin(SubtitleOverlay.class)
public class SubtitleOverlayArmorMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void blue$in(GuiGraphicsExtractor c, CallbackInfo ci) { ArmorPush.begin(ArmorPush.SUBS, c, -ArmorHudMode.pushSubtitles()); }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void blue$out(GuiGraphicsExtractor c, CallbackInfo ci) { ArmorPush.end(ArmorPush.SUBS, c); }
}