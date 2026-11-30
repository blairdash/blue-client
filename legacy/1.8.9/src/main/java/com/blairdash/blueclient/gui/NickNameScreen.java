package com.blairdash.blueclient.gui;

import com.blairdash.blueclient.ConfigStorage;
import com.blairdash.blueclient.ModConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import java.io.IOException;

/** Nick Hider: type any name to show instead of yours (chat, scoreboard, tab list, disconnect messages). */
final class NickNameScreen extends GuiScreen {
    private final GuiScreen parent;
    private GuiTextField field;

    NickNameScreen(GuiScreen parent) { this.parent = parent; }

    private int pw() { return Math.min(width - 20, 300); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return height / 2 - 50; }
    private int doneX() { return px() + pw() - 76; }
    private int doneY() { return py() + 72; }

    @Override
    public void initGui() {
        field = new GuiTextField(0, fontRendererObj, px() + 14, py() + 44, pw() - 28, 18);
        field.setMaxStringLength(32);
        field.setText(ModConfig.nickHiderName == null ? "You" : ModConfig.nickHiderName);
        field.setFocused(true);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        Ui.fill(0, 0, width + 4, height + 4, Ui.DIM);
        int px = px(), py = py(), pw = pw();
        Ui.rrect(px - 1, py - 1, pw + 2, 102, Ui.PANEL_EDGE);
        Ui.rrect(px, py, pw, 100, Ui.PANEL);
        Ui.fill(px, py, px + pw, py + 26, Ui.HEADER);
        Ui.text(fontRendererObj, "NICK HIDER", px + 10, py + 9, Ui.TEXT);
        Ui.text(fontRendererObj, "Name shown instead of yours", px + 14, py + 32, Ui.MUTED);
        field.drawTextBox();
        boolean hd = Ui.inside(mx, my, doneX(), doneY(), 66, 18);
        Ui.rrect(doneX(), doneY(), 66, 18, hd ? Ui.ACCENT : Ui.ACCENT_DARK);
        Ui.label(fontRendererObj, "DONE", doneX(), doneY(), 66, 18, 0xFFFFFFFF);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button == 0 && Ui.inside(mx, my, doneX(), doneY(), 66, 18)) { close(); return; }
        field.mouseClicked(mx, my, button);
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == 1 || keyCode == 28) { close(); return; }
        field.textboxKeyTyped(typed, keyCode);
    }

    @Override
    public void updateScreen() { field.updateCursorCounter(); }

    private void close() {
        String t = field.getText().trim();
        ModConfig.nickHiderName = t.isEmpty() ? "You" : t;
        ConfigStorage.save();
        mc.displayGuiScreen(parent);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
