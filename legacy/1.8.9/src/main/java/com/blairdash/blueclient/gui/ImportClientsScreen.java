package com.blairdash.blueclient.gui;

import com.blairdash.blueclient.features.ClientImporter;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** "Import Client Settings": pick Lunar Client, Badlion, Feather or Dawn, then one of its profiles. Only reads the other client's files. */
public class ImportClientsScreen extends GuiScreen {
    private static final int PER_PAGE = 6;
    private final GuiScreen parent;
    private final List<ClientImporter.Source> sources = ClientImporter.detect();
    private int sel = -1, page = 0;
    private String message = "";

    public ImportClientsScreen(GuiScreen parent) { this.parent = parent; }

    private int top() { return Math.max(60, this.height / 2 - 70); }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int cx = this.width / 2, top = top();
        if (sel < 0) {
            int n = sources.size(), gap = 6, w = Math.min(110, (this.width - 40 - gap * (n - 1)) / n);
            int x0 = cx - (n * w + (n - 1) * gap) / 2;
            for (int i = 0; i < n; i++) {
                GuiButton b = new GuiButton(i, x0 + i * (w + gap), top, w, 40, sources.get(i).name);
                b.enabled = !sources.get(i).profiles.isEmpty();
                this.buttonList.add(b);
            }
            this.buttonList.add(new GuiButton(203, cx - 50, top + 90, 100, 20, "Close"));
            return;
        }
        ClientImporter.Source s = sources.get(sel);
        int from = page * PER_PAGE, to = Math.min(s.profiles.size(), from + PER_PAGE);
        for (int i = from; i < to; i++) this.buttonList.add(new GuiButton(100 + i, cx - 120, top + (i - from) * 24, 240, 20, s.profiles.get(i).name));
        int by = top + PER_PAGE * 24 + 22;
        GuiButton prev = new GuiButton(200, cx - 120, by, 60, 20, "< Prev");
        prev.enabled = page > 0;
        GuiButton next = new GuiButton(201, cx + 60, by, 60, 20, "Next >");
        next.enabled = to < s.profiles.size();
        this.buttonList.add(prev);
        this.buttonList.add(next);
        this.buttonList.add(new GuiButton(202, cx - 50, by, 100, 20, "Back"));
        this.buttonList.add(new GuiButton(203, cx - 50, by + 26, 100, 20, "Done"));
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        if (b.id < 100) { sel = b.id; page = 0; message = ""; initGui(); return; }
        if (b.id == 200) { page--; initGui(); return; }
        if (b.id == 201) { page++; initGui(); return; }
        if (b.id == 202) { sel = -1; page = 0; message = ""; initGui(); return; }
        if (b.id == 203) { this.mc.displayGuiScreen(parent); return; }
        if (b.id >= 100 && sel >= 0) message = ClientImporter.apply(sources.get(sel).profiles.get(b.id - 100));
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == 1) { this.mc.displayGuiScreen(parent); return; }
        super.keyTyped(c, code);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        int cx = this.width / 2, top = top();
        drawCenteredString(this.fontRendererObj, "Import Client Settings", cx, top - 46, 0xFFFFFFFF);
        if (sel < 0) {
            drawCenteredString(this.fontRendererObj, "Select the client you want to import from.", cx, top - 30, 0xFFAAAAAA);
            int n = sources.size(), gap = 6, w = Math.min(110, (this.width - 40 - gap * (n - 1)) / n);
            int x0 = cx - (n * w + (n - 1) * gap) / 2;
            for (int i = 0; i < n; i++) {
                int c = sources.get(i).profiles.size();
                String t = c == 0 ? "not found" : c + (c == 1 ? " profile found" : " profiles found");
                drawCenteredString(this.fontRendererObj, t, x0 + i * (w + gap) + w / 2, top + 46, 0xFF8899AA);
            }
            drawCenteredString(this.fontRendererObj, "Imports mod on/off states and the crosshair. Nothing is changed in the other client.", cx, top + 70, 0xFF778899);
        } else {
            drawCenteredString(this.fontRendererObj, "Import from " + sources.get(sel).name + ": pick a profile", cx, top - 30, 0xFFAAAAAA);
            if (!message.isEmpty()) drawCenteredString(this.fontRendererObj, message, cx, top + PER_PAGE * 24 + 76, 0xFF55FF55);
        }
        super.drawScreen(mx, my, pt);
    }
}