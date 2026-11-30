package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.features.ArmorHudMode;
import com.blairdash.blueclient.features.ArmorPush;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armor HUD mode: moves vanilla's boss bars out of the Armor HUD's way. */
@Mixin(BossBarHud.class)
public class BossBarHudArmorMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void blue$in(DrawContext c, CallbackInfo ci) { ArmorPush.begin(ArmorPush.BOSS, c, ArmorHudMode.pushBossBars()); }

    @Inject(method = "render", at = @At("RETURN"))
    private void blue$out(DrawContext c, CallbackInfo ci) { ArmorPush.end(ArmorPush.BOSS, c); }
}