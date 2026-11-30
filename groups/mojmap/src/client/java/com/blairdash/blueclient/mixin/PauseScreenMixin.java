package com.blairdash.blueclient.mixin;

import com.blairdash.blueclient.gui.BlueMenuConfig;
import com.blairdash.blueclient.gui.BluePause;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blue pause menu: restyles whatever buttons the game menu ended up with (vanilla's, other mods', the server's). */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void blue$layout(CallbackInfo ci) {
        if (!BlueMenuConfig.blueMenu()) return;
        BluePause.layout(this, Minecraft.getInstance(), this::addRenderableWidget);
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void blue$noBlur(GuiGraphicsExtractor c, int mx, int my, float delta, CallbackInfo ci) {
        if (BlueMenuConfig.blueMenu()) ci.cancel();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void blue$render(GuiGraphicsExtractor c, int mx, int my, float delta, CallbackInfo ci) {
        if (!BlueMenuConfig.blueMenu()) return;
        BluePause.render(this, this.font, c, mx, my);
        ci.cancel();
    }
}
