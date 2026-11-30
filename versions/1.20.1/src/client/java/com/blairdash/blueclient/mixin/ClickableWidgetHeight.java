package com.blairdash.blueclient.mixin;

import net.minecraft.client.gui.widget.ClickableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.20.1 has no ClickableWidget.setHeight. */
@Mixin(ClickableWidget.class)
public interface ClickableWidgetHeight {
    @Accessor("height") void blue$height(int h);
}
