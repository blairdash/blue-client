package com.blairdash.blueclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Add and remove the custom buttons of the pause menu. */
public class PauseButtonsScreen extends Screen {
    private final Screen parent;
    private EditBox label, value;
    private int type;
    private Button typeBtn;

    public PauseButtonsScreen(Screen parent) {
        super(Component.literal("Pause menu buttons"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2, y = 40;
        label = new EditBox(font, cx - 150, y + 12, 300, 18, Component.literal("Label"));
        label.setMaxLength(24);
        label.setHint(Component.literal("Button label, e.g. Discord"));
        addRenderableWidget(label);
        typeBtn = Button.builder(Component.literal("Action: " + BluePause.TYPES[type]), b -> {
            type = (type + 1) % BluePause.TYPES.length;
            b.setMessage(Component.literal("Action: " + BluePause.TYPES[type]));
        }).bounds(cx - 150, y + 36, 300, 18).build();
        addRenderableWidget(typeBtn);
        value = new EditBox(font, cx - 150, y + 72, 300, 18, Component.literal("Value"));
        value.setMaxLength(200);
        value.setHint(Component.literal("URL, command (no slash) or message"));
        addRenderableWidget(value);
        addRenderableWidget(Button.builder(Component.literal("Add button"), b -> {
            if (label.getValue().isBlank() || value.getValue().isBlank()) return;
            BluePause.custom().add(new BluePause.Custom(label.getValue().trim(), type, value.getValue().trim()));
            BluePause.save();
            label.setValue(""); value.setValue("");
            rebuildWidgets();
        }).bounds(cx - 150, y + 98, 148, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(cx + 2, y + 98, 148, 18).build());

        List<BluePause.Custom> list = BluePause.custom();
        int ry = y + 134;
        for (int i = 0; i < list.size() && ry < height - 24; i++, ry += 20) {
            final int idx = i;
            addRenderableWidget(Button.builder(Component.literal("Remove"), b -> {
                BluePause.custom().remove(idx);
                BluePause.save();
                rebuildWidgets();
            }).bounds(cx + 90, ry, 60, 16).build());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor c, int mx, int my, float delta) {
        super.extractRenderState(c, mx, my, delta);
        int cx = width / 2, y = 40;
        c.centeredText(font, "Pause menu buttons", cx, 18, 0xFFFFFFFF);
        c.text(font, "Label", cx - 150, y + 2, 0xFFAAAAAA);
        c.text(font, "Value (URL / command without slash / chat message)", cx - 150, y + 62, 0xFFAAAAAA);
        List<BluePause.Custom> list = BluePause.custom();
        int ry = y + 134;
        if (list.isEmpty()) c.text(font, "No custom buttons yet.", cx - 150, ry + 4, 0xFF888888);
        for (int i = 0; i < list.size() && ry < height - 24; i++, ry += 20) {
            BluePause.Custom b = list.get(i);
            String v = b.value.length() > 32 ? b.value.substring(0, 32) + "..." : b.value;
            c.text(font, b.label + "  [" + BluePause.TYPES[Math.max(0, Math.min(b.type, 2))] + "]  " + v, cx - 150, ry + 4, 0xFFFFFFFF);
        }
    }

    @Override
    public void onClose() { Minecraft.getInstance().gui.setScreen(parent); }
}

