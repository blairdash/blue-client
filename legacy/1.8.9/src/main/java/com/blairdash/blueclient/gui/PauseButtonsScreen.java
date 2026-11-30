package com.blairdash.blueclient.gui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import java.io.IOException;
import java.util.List;

/** Add / remove custom pause menu buttons. Type: URL, command (/...) or chat message. */
public final class PauseButtonsScreen extends GuiScreen {
    private static final String[] TYPES = { "Open URL", "Run command", "Send chat" };
    private final GuiScreen parent;
    private GuiTextField label, value;
    private int type;

    public PauseButtonsScreen(GuiScreen parent) { this.parent = parent; }

    private int pw() { return Math.min(width - 20, 320); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return Math.max(10, height / 2 - 100); }

    @Override
    public void initGui() {
        label = new GuiTextField(0, fontRendererObj, px() + 14, py() + 44, 110, 18);
        label.setMaxStringLength(20);
        value = new GuiTextField(1, fontRendererObj, px() + 14, py() + 78, pw() - 28, 18);
        value.setMaxStringLength(200);
        label.setFocused(true);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        Ui.res = 1;
        Ui.fill(0, 0, width + 4, height + 4, Ui.DIM);
        int px = px(), py = py(), pw = pw();
        Ui.rrect(px - 1, py - 1, pw + 2, 212, Ui.PANEL_EDGE);
        Ui.rrect(px, py, pw, 210, Ui.PANEL);
        Ui.fill(px, py, px + pw, py + 26, Ui.HEADER);
        Ui.text(fontRendererObj, "PAUSE MENU BUTTONS", px + 10, py + 9, Ui.TEXT);
        Ui.text(fontRendererObj, "Label", px + 14, py + 32, Ui.MUTED);
        Ui.text(fontRendererObj, "Action", px + 134, py + 32, Ui.MUTED);
        label.drawTextBox();
        boolean ht = Ui.inside(mx, my, px + 134, py + 44, pw - 148, 18);
        Ui.rrect(px + 134, py + 44, pw - 148, 18, ht ? Ui.CARD_HOVER : Ui.CARD);
        Ui.label(fontRendererObj, TYPES[type], px + 134, py + 44, pw - 148, 18, Ui.TEXT);
        Ui.text(fontRendererObj, type == 0 ? "URL" : type == 1 ? "Command" : "Message", px + 14, py + 66, Ui.MUTED);
        value.drawTextBox();
        boolean ha = Ui.inside(mx, my, px + 14, py + 102, 60, 18);
        Ui.rrect(px + 14, py + 102, 60, 18, ha ? Ui.ACCENT : Ui.ACCENT_DARK);
        Ui.label(fontRendererObj, "ADD", px + 14, py + 102, 60, 18, 0xFFFFFFFF);
        List<PauseButtons.Custom> l = PauseButtons.list();
        int y = py + 128;
        for (int i = 0; i < l.size() && i < 5; i++, y += 14) {
            Ui.text(fontRendererObj, Ui.clip(fontRendererObj, l.get(i).label + "  -  " + l.get(i).value, pw - 56), px + 14, y, Ui.TEXT);
            boolean hx = Ui.inside(mx, my, px + pw - 30, y - 2, 16, 12);
            Ui.icon("x", px + pw - 28, y - 1, 10);
        }
        boolean hd = Ui.inside(mx, my, px + pw - 76, py + 186, 66, 18);
        Ui.rrect(px + pw - 76, py + 186, 66, 18, hd ? Ui.ACCENT : Ui.ACCENT_DARK);
        Ui.label(fontRendererObj, "DONE", px + pw - 76, py + 186, 66, 18, 0xFFFFFFFF);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        int px = px(), py = py(), pw = pw();
        if (button == 0) {
            if (Ui.inside(mx, my, px + pw - 76, py + 186, 66, 18)) { mc.displayGuiScreen(parent); return; }
            if (Ui.inside(mx, my, px + 134, py + 44, pw - 148, 18)) { type = (type + 1) % TYPES.length; return; }
            if (Ui.inside(mx, my, px + 14, py + 102, 60, 18)) {
                if (!label.getText().trim().isEmpty() && !value.getText().trim().isEmpty()) {
                    PauseButtons.Custom c = new PauseButtons.Custom();
                    c.label = label.getText().trim(); c.type = type; c.value = value.getText().trim();
                    PauseButtons.list().add(c); PauseButtons.save();
                    label.setText(""); value.setText("");
                }
                return;
            }
            List<PauseButtons.Custom> l = PauseButtons.list();
            int y = py + 128;
            for (int i = 0; i < l.size() && i < 5; i++, y += 14) {
                if (Ui.inside(mx, my, px + pw - 30, y - 2, 16, 12)) { l.remove(i); PauseButtons.save(); return; }
            }
        }
        label.mouseClicked(mx, my, button);
        value.mouseClicked(mx, my, button);
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == 1) { mc.displayGuiScreen(parent); return; }
        if (keyCode == 15) { boolean f = label.isFocused(); label.setFocused(!f); value.setFocused(f); return; }
        label.textboxKeyTyped(typed, keyCode);
        value.textboxKeyTyped(typed, keyCode);
    }

    @Override
    public void updateScreen() { label.updateCursorCounter(); value.updateCursorCounter(); }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
