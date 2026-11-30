package com.blairdash.blueclient.gui;

import com.blairdash.blueclient.mods.ClientImporter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/**
 * "Import Client Settings": pick Lunar Client, Badlion, Feather or Dawn, then one of its profiles. Only reads the other
 * client's files; what has an equivalent in Blue Client (mod toggles, the crosshair) is applied.
 */
public class ImportClientsScreen extends Screen {
    private static final int PER_PAGE = 6;
    private final Screen parent;
    private final List<ClientImporter.Source> sources;
    private final int sel, page;
    private final String message;

    public ImportClientsScreen(Screen parent) { this(parent, ClientImporter.detect(), -1, 0, ""); }

    private ImportClientsScreen(Screen parent, List<ClientImporter.Source> sources, int sel, int page, String message) {
        super(Text.literal("Import Client Settings"));
        this.parent = parent; this.sources = sources; this.sel = sel; this.page = page; this.message = message;
    }

    private void go(Screen s) { MinecraftClient.getInstance().setScreen(s); }

    @Override
    protected void init() {
        int cx = width / 2, top = Math.max(60, height / 2 - 70);
        if (sel < 0) {
            int n = sources.size(), gap = 6, w = Math.min(110, (width - 40 - gap * (n - 1)) / n);
            int x0 = cx - (n * w + (n - 1) * gap) / 2;
            for (int i = 0; i < n; i++) {
                final int idx = i;
                ClientImporter.Source s = sources.get(i);
                ButtonWidget b = ButtonWidget.builder(Text.literal(s.name), btn -> go(new ImportClientsScreen(parent, sources, idx, 0, ""))).dimensions(x0 + i * (w + gap), top, w, 40).build();
                b.active = !s.profiles.isEmpty();
                addDrawableChild(b);
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> close()).dimensions(cx - 50, top + 90, 100, 20).build());
            return;
        }
        ClientImporter.Source s = sources.get(sel);
        int from = page * PER_PAGE, to = Math.min(s.profiles.size(), from + PER_PAGE);
        for (int i = from; i < to; i++) {
            final ClientImporter.Profile p = s.profiles.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal(p.name), btn -> go(new ImportClientsScreen(parent, sources, sel, page, ClientImporter.apply(p)))).dimensions(cx - 120, top + (i - from) * 24, 240, 20).build());
        }
        int by = top + PER_PAGE * 24 + 22;
        ButtonWidget prev = ButtonWidget.builder(Text.literal("< Prev"), b -> go(new ImportClientsScreen(parent, sources, sel, page - 1, message))).dimensions(cx - 120, by, 60, 20).build();
        prev.active = page > 0;
        ButtonWidget next = ButtonWidget.builder(Text.literal("Next >"), b -> go(new ImportClientsScreen(parent, sources, sel, page + 1, message))).dimensions(cx + 60, by, 60, 20).build();
        next.active = to < s.profiles.size();
        addDrawableChild(prev);
        addDrawableChild(next);
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> go(new ImportClientsScreen(parent, sources, -1, 0, ""))).dimensions(cx - 50, by, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(cx - 50, by + 26, 100, 20).build());
    }

    @Override
    public void close() { MinecraftClient.getInstance().setScreen(parent); }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2, top = Math.max(60, height / 2 - 70);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Import Client Settings"), cx, top - 46, 0xFFFFFFFF);
        if (sel < 0) {
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("Select the client you want to import from."), cx, top - 30, 0xFFAAAAAA);
            int n = sources.size(), gap = 6, w = Math.min(110, (width - 40 - gap * (n - 1)) / n);
            int x0 = cx - (n * w + (n - 1) * gap) / 2;
            for (int i = 0; i < n; i++) {
                int c = sources.get(i).profiles.size();
                String t = c == 0 ? "not found" : c + (c == 1 ? " profile found" : " profiles found");
                context.drawCenteredTextWithShadow(textRenderer, Text.literal(t), x0 + i * (w + gap) + w / 2, top + 46, 0xFF8899AA);
            }
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("Imports mod on/off states and the crosshair. Nothing is changed in the other client."), cx, top + 70, 0xFF778899);
        } else {
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("Import from " + sources.get(sel).name + ": pick a profile"), cx, top - 30, 0xFFAAAAAA);
            if (!message.isEmpty()) context.drawCenteredTextWithShadow(textRenderer, Text.literal(message), cx, top + PER_PAGE * 24 + 76, 0xFF55FF55);
        }
    }

    @Override
    public boolean shouldPause() { return false; }
}
