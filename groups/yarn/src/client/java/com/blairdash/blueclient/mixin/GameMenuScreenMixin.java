package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.gui.BlueMenuConfig;
import com.blairdash.blueclient.gui.BluePause;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blue pause menu: restyles whatever buttons the game menu ended up with (vanilla's, other mods', the server's). */
@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {
    protected GameMenuScreenMixin(Text title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void blue$layout(CallbackInfo ci) {
        if (!BlueMenuConfig.blueMenu()) return;
        BluePause.layout(this, MinecraftClient.getInstance(), this::addDrawableChild);
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void blue$noBlur(DrawContext c, int mx, int my, float delta, CallbackInfo ci) {
        if (BlueMenuConfig.blueMenu()) ci.cancel();
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void blue$render(DrawContext c, int mx, int my, float delta, CallbackInfo ci) {
        if (!BlueMenuConfig.blueMenu()) return;
        BluePause.render(this, this.textRenderer, c, mx, my);
        ci.cancel();
    }
}
