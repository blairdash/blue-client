package com.blairdash.blueclient.gui;

import com.blairdash.blueclient.ConfigStorage;
import com.blairdash.blueclient.features.ArmorHud;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Armor HUD options: the Blue Client layout (horizontal, hands, durability) or every option of the Armor HUD mode. */
final class ArmorOptionsScreen extends GuiScreen {
    private static final int ROW = 22, SLIDER_ROW = SliderControl.HEIGHT + 6;

    private static final class Row {
        final String label, key, group; final int kind; final String[] options; final int min, max;
        SliderControl slider;
        Row(String group, int kind, String label, String key, int min, int max, String... options) {
            this.group = group; this.kind = kind; this.label = label; this.key = key; this.min = min; this.max = max; this.options = options;
        }
        int height() { return kind == 2 ? SLIDER_ROW : ROW; }
    }

    private final GuiScreen parent;
    private final List<Row> all = new ArrayList<Row>();
    private final List<Row> shown = new ArrayList<Row>();
    private int scroll;

    ArmorOptionsScreen(GuiScreen parent) {
        this.parent = parent;
        all.add(new Row(null, 1, "Mode", "mode", 0, 1, "Blue Client", "Armor HUD"));
        all.add(new Row("blue", 0, "Horizontal layout", "horizontal", 0, 1));
        all.add(new Row("blue", 0, "Show held item", "hands", 0, 1));
        all.add(new Row("blue", 0, "Show durability number", "durability", 0, 1));
        all.add(new Row("ahud", 1, "Anchor", "a_anchor", 0, 4, "Top center", "Top", "Vertical center", "Bottom", "Hotbar"));
        all.add(new Row("ahud", 1, "Side", "a_side", 0, 1, "Left", "Right"));
        all.add(new Row("ahud", 2, "Offset X", "a_offx", -300, 300));
        all.add(new Row("ahud", 2, "Offset Y", "a_offy", -300, 300));
        all.add(new Row("ahud", 1, "Style", "a_style", 0, 1, "Hotbar", "None"));
        all.add(new Row("ahud", 1, "Orientation", "a_orient", 0, 1, "Horizontal", "Vertical"));
        all.add(new Row("ahud", 1, "Show widget", "a_shown", 0, 3, "Always", "If any present", "Not empty", "Damaged pieces"));
        all.add(new Row("ahud", 1, "Durability display", "a_dura", 0, 2, "Bar", "Numeric", "Percentage"));
        all.add(new Row("ahud", 0, "Held item durability", "a_maindura", 0, 1));
        all.add(new Row("ahud", 0, "Reverse order", "a_reversed", 0, 1));
        all.add(new Row("ahud", 0, "Empty slot icons", "a_icons", 0, 1));
        all.add(new Row("ahud", 0, "Low durability warning", "a_warn", 0, 1));
        all.add(new Row("ahud", 0, "Armor breaking sound", "a_sound", 0, 1));
        all.add(new Row("ahud", 2, "Warn below (durability)", "a_minval", 0, 250));
        all.add(new Row("ahud", 2, "Warn below (%)", "a_minpct", 0, 100));
        all.add(new Row("ahud", 2, "Warning bob intensity", "a_bob", 0, 10));
        for (final Row r : all) {
            if (r.kind == 2) r.slider = new SliderControl(r.label, r.min, r.max, 0, new java.util.function.Supplier<Double>() {
                public Double get() { return (double) ArmorHud.opt(r.key); }
            }, new java.util.function.Consumer<Double>() {
                public void accept(Double v) { ArmorHud.setOpt(r.key, (int) Math.round(v)); }
            });
        }
        rebuild();
    }

    private void rebuild() {
        shown.clear();
        String grp = ArmorHud.armorHudMode() ? "ahud" : "blue";
        for (Row r : all) if (r.group == null || r.group.equals(grp)) shown.add(r);
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    private int contentHeight() { int h = 0; for (Row r : shown) h += r.height(); return h + (ArmorHud.armorHudMode() ? 8 : 34); }
    private int pw() { return Math.min(width - 20, 330); }
    private int ph() { return Math.min(height - 20, 70 + Math.min(contentHeight(), 220)); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }
    private int bodyTop() { return py() + 32; }
    private int bodyBottom() { return py() + ph() - 34; }
    private int doneX() { return px() + pw() - 76; }
    private int doneY() { return py() + ph() - 26; }
    private int maxScroll() { return Math.max(0, contentHeight() - (bodyBottom() - bodyTop())); }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        Ui.fill(0, 0, width + 4, height + 4, Ui.DIM);
        int px = px(), py = py(), pw = pw(), ph = ph();
        Ui.rrect(px - 1, py - 1, pw + 2, ph + 2, Ui.PANEL_EDGE);
        Ui.rrect(px, py, pw, ph, Ui.PANEL);
        Ui.fill(px, py, px + pw, py + 26, Ui.HEADER);
        Ui.text(fontRendererObj, "ARMOR HUD", px + 10, py + 9, Ui.TEXT);

        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        Ui.scissor(px, bodyTop(), pw, bodyBottom() - bodyTop());
        int y = bodyTop() - scroll + 4, x = px + 14, w = pw - 28;
        for (Row r : shown) {
            if (r.kind == 2) { r.slider.place(x, y, w); r.slider.render(fontRendererObj, mx, my); }
            else if (r.kind == 0) {
                Ui.text(fontRendererObj, r.label, x, y + 5, Ui.TEXT);
                Ui.toggle(x + w - 26, y + 4, ArmorHud.opt(r.key) == 1, Ui.inside(mx, my, x, y, w, ROW));
            } else {
                Ui.text(fontRendererObj, r.label, x, y + 5, Ui.TEXT);
                String t = r.options[Math.max(0, Math.min(ArmorHud.opt(r.key), r.options.length - 1))];
                int bw = Math.max(70, Ui.width(t) + 14);
                boolean hv = Ui.inside(mx, my, x + w - bw, y, bw, 17);
                Ui.card(x + w - bw, y, bw, 17, 8, hv ? Ui.SELECTED : Ui.FIELD, hv ? Ui.ACCENT : Ui.PANEL_EDGE);
                Ui.label(fontRendererObj, t, x + w - bw, y, bw, 17, Ui.TEXT);
            }
            y += r.height();
        }
        if (!ArmorHud.armorHudMode()) {
            boolean hp = Ui.inside(mx, my, x, y + 4, 110, 18);
            Ui.rrect(x, y + 4, 110, 18, hp ? Ui.CARD_HOVER : Ui.CARD);
            Ui.label(fontRendererObj, "EDIT POSITION", x, y + 4, 110, 18, Ui.TEXT);
        }
        Ui.endScissor();

        boolean hr = Ui.inside(mx, my, px + 10, doneY(), 70, 18);
        Ui.rrect(px + 10, doneY(), 70, 18, hr ? Ui.CARD_HOVER : Ui.CARD);
        Ui.label(fontRendererObj, "RESET", px + 10, doneY(), 70, 18, Ui.MUTED);
        boolean hd = Ui.inside(mx, my, doneX(), doneY(), 66, 18);
        Ui.rrect(doneX(), doneY(), 66, 18, hd ? Ui.ACCENT : Ui.ACCENT_DARK);
        Ui.label(fontRendererObj, "DONE", doneX(), doneY(), 66, 18, 0xFFFFFFFF);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button == 0) {
            if (Ui.inside(mx, my, doneX(), doneY(), 66, 18)) { close(); return; }
            if (Ui.inside(mx, my, px() + 10, doneY(), 70, 18)) {
                for (Row r : all) ArmorHud.setOpt(r.key, ArmorHud.def(r.key));
                ConfigStorage.save(); rebuild(); return;
            }
            if (my >= bodyTop() && my < bodyBottom()) {
                int y = bodyTop() - scroll + 4, x = px() + 14, w = pw() - 28;
                for (Row r : shown) {
                    if (r.kind == 2) { if (r.slider.mouseClicked(mx, my)) return; }
                    else if (r.kind == 0) {
                        if (Ui.inside(mx, my, x, y, w, ROW)) { ArmorHud.setOpt(r.key, ArmorHud.opt(r.key) == 1 ? 0 : 1); ConfigStorage.save(); return; }
                    } else {
                        String t = r.options[Math.max(0, Math.min(ArmorHud.opt(r.key), r.options.length - 1))];
                        int bw = Math.max(70, Ui.width(t) + 14);
                        if (Ui.inside(mx, my, x + w - bw, y, bw, 17)) {
                            ArmorHud.setOpt(r.key, (ArmorHud.opt(r.key) + 1) % r.options.length);
                            ConfigStorage.save(); rebuild(); return;
                        }
                    }
                    y += r.height();
                }
                if (!ArmorHud.armorHudMode() && Ui.inside(mx, my, x, y + 4, 110, 18)) {
                    ConfigStorage.save(); mc.displayGuiScreen(new HudPositionScreen(this)); return;
                }
            }
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        for (Row r : shown) if (r.slider != null && r.slider.mouseDragged(mx)) return;
        super.mouseClickMove(mx, my, button, time);
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        boolean saved = false;
        for (Row r : all) if (r.slider != null) saved |= r.slider.mouseReleased();
        if (saved) ConfigStorage.save();
        super.mouseReleased(mx, my, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) scroll = Math.max(0, Math.min(maxScroll(), scroll - (d > 0 ? 14 : -14)));
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == 1) { close(); return; }
        super.keyTyped(typed, keyCode);
    }

    private void close() { ConfigStorage.save(); mc.displayGuiScreen(parent); }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
