package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.features.ArmorHudMode;
import com.blairdash.blueclient.features.ArmorPush;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.SubtitlesHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armor HUD mode: moves vanilla's subtitles out of the Armor HUD's way. */
@Mixin(SubtitlesHud.class)
public class SubtitlesHudArmorMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void blue$in(DrawContext c, CallbackInfo ci) { ArmorPush.begin(ArmorPush.SUBS, c, -ArmorHudMode.pushSubtitles()); }

    @Inject(method = "render", at = @At("RETURN"))
    private void blue$out(DrawContext c, CallbackInfo ci) { ArmorPush.end(ArmorPush.SUBS, c); }
}