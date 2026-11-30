package com.blairdash.blueclient.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Add and remove the custom buttons of the pause menu. */
public class PauseButtonsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget label, value;
    private int type;
    private ButtonWidget typeBtn;

    public PauseButtonsScreen(Screen parent) {
        super(Text.literal("Pause menu buttons"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2, y = 40;
        label = new TextFieldWidget(textRenderer, cx - 150, y + 12, 300, 18, Text.literal("Label"));
        label.setMaxLength(24);
        label.setPlaceholder(Text.literal("Button label, e.g. Discord"));
        addDrawableChild(label);
        typeBtn = ButtonWidget.builder(Text.literal("Action: " + BluePause.TYPES[type]), b -> {
            type = (type + 1) % BluePause.TYPES.length;
            b.setMessage(Text.literal("Action: " + BluePause.TYPES[type]));
        }).dimensions(cx - 150, y + 36, 300, 18).build();
        addDrawableChild(typeBtn);
        value = new TextFieldWidget(textRenderer, cx - 150, y + 72, 300, 18, Text.literal("Value"));
        value.setMaxLength(200);
        value.setPlaceholder(Text.literal("URL, command (no slash) or message"));
        addDrawableChild(value);
        addDrawableChild(ButtonWidget.builder(Text.literal("Add button"), b -> {
            if (label.getText().isBlank() || value.getText().isBlank()) return;
            BluePause.custom().add(new BluePause.Custom(label.getText().trim(), type, value.getText().trim()));
            BluePause.save();
            label.setText(""); value.setText("");
            clearAndInit();
        }).dimensions(cx - 150, y + 98, 148, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(cx + 2, y + 98, 148, 18).build());

        List<BluePause.Custom> list = BluePause.custom();
        int ry = y + 134;
        for (int i = 0; i < list.size() && ry < height - 24; i++, ry += 20) {
            final int idx = i;
            addDrawableChild(ButtonWidget.builder(Text.literal("Remove"), b -> {
                BluePause.custom().remove(idx);
                BluePause.save();
                clearAndInit();
            }).dimensions(cx + 90, ry, 60, 16).build());
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        int cx = width / 2, y = 40;
        c.drawCenteredTextWithShadow(textRenderer, "Pause menu buttons", cx, 18, 0xFFFFFFFF);
        c.drawTextWithShadow(textRenderer, "Label", cx - 150, y + 2, 0xFFAAAAAA);
        c.drawTextWithShadow(textRenderer, "Value (URL / command without slash / chat message)", cx - 150, y + 62, 0xFFAAAAAA);
        List<BluePause.Custom> list = BluePause.custom();
        int ry = y + 134;
        if (list.isEmpty()) c.drawTextWithShadow(textRenderer, "No custom buttons yet.", cx - 150, ry + 4, 0xFF888888);
        for (int i = 0; i < list.size() && ry < height - 24; i++, ry += 20) {
            BluePause.Custom b = list.get(i);
            String v = b.value.length() > 32 ? b.value.substring(0, 32) + "..." : b.value;
            c.drawTextWithShadow(textRenderer, b.label + "  [" + BluePause.TYPES[Math.max(0, Math.min(b.type, 2))] + "]  " + v, cx - 150, ry + 4, 0xFFFFFFFF);
        }
    }

    @Override
    public void close() { MinecraftClient.getInstance().setScreen(parent); }
}
