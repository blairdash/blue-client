package com.blairdash.blueclient.gui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Blue Client pause menu: takes the buttons vanilla (and any mod or server) put on the game menu and lays them out in the
 * Blue main-menu style, then appends custom buttons. Custom buttons come from {@code pause_buttons.json} (edited in game with
 * the "+" button) or from code through {@link #register(String, Runnable)}.
 */
public final class BluePause {
    private BluePause() { }

    public static final String[] TYPES = {"URL", "Command", "Chat message"};

    /** A user-defined button. type: 0 = open URL, 1 = run command (without the slash), 2 = send chat message. */
    public static final class Custom {
        public String label = "";
        public int type;
        public String value = "";
        Custom() { }
        public Custom(String label, int type, String value) { this.label = label; this.type = type; this.value = value; }
    }

    private static final List<Custom> custom = new ArrayList<>();
    private static final List<Object[]> api = new CopyOnWriteArrayList<>();
    private static boolean loaded;

    /** Lets other code add a button to the pause menu (shown after the vanilla buttons, before Disconnect). */
    public static void register(String label, Runnable action) { api.add(new Object[] { label, action }); }

    private static Path file() {
        String localAppData = System.getenv("LOCALAPPDATA");
        Path base = localAppData != null ? Path.of(localAppData) : Path.of(System.getProperty("user.home"), ".config");
        Path dir = base.resolve("BlueClient");
        try { Files.createDirectories(dir); } catch (IOException ignored) { }
        return dir.resolve("pause_buttons.json");
    }

    public static List<Custom> custom() {
        if (!loaded) {
            loaded = true;
            try {
                if (Files.exists(file())) {
                    List<Custom> l = new Gson().fromJson(Files.readString(file()), new TypeToken<List<Custom>>() { }.getType());
                    if (l != null) custom.addAll(l);
                }
            } catch (Exception ignored) { }
        }
        return custom;
    }

    public static void save() {
        try { Files.writeString(file(), new Gson().toJson(custom())); } catch (IOException ignored) { }
    }

    static void run(MinecraftClient mc, Custom c) {
        try {
            String v = c.value == null ? "" : c.value.trim();
            if (v.isEmpty()) return;
            switch (c.type) {
                case 0 -> net.minecraft.util.Util.getOperatingSystem().open(URI.create(v.startsWith("http") ? v : "https://" + v));
                case 1 -> { if (mc.player != null) mc.player.networkHandler.sendChatCommand(v.startsWith("/") ? v.substring(1) : v); mc.setScreen(null); }
                default -> { if (mc.player != null) mc.player.networkHandler.sendChatMessage(v); mc.setScreen(null); }
            }
        } catch (Exception ignored) { }
    }

    // ---- layout ----------------------------------------------------------------------------------------
    private static int gs(MinecraftClient mc) { return Math.max(1, (int) Math.round(mc.getWindow().getScaleFactor())); }
    private static int uiScale(MinecraftClient mc) {
        int fh = mc.getWindow().getFramebufferHeight();
        int s = Math.max(1, Math.round(fh / 540f));
        return (s < 2 && fh >= 440) ? 2 : s;
    }
    private static float k(MinecraftClient mc) { return uiScale(mc) / (float) gs(mc); }
    private static int uw(MinecraftClient mc) { return mc.getWindow().getFramebufferWidth() / uiScale(mc); }
    private static int uh(MinecraftClient mc) { return mc.getWindow().getFramebufferHeight() / uiScale(mc); }

    private static ButtonWidget editButton;
    private static final List<ButtonWidget> all = new ArrayList<>();
    private static ButtonWidget primary;

    /** Re-lays out the screen's buttons. {@code adder} must be the screen's addDrawableChild. */
    public static void layout(Screen s, MinecraftClient mc, Consumer<ButtonWidget> adder) {
        all.clear();
        List<ButtonWidget> vanilla = new ArrayList<>();
        for (Element e : s.children()) if (e instanceof ButtonWidget b) vanilla.add(b);
        if (vanilla.isEmpty()) return;

        // rows as vanilla laid them out (same y = same row), top to bottom
        TreeMap<Integer, List<ButtonWidget>> rows = new TreeMap<>();
        for (ButtonWidget b : vanilla) rows.computeIfAbsent(b.getY(), y -> new ArrayList<>()).add(b);
        List<List<ButtonWidget>> list = new ArrayList<>(rows.values());
        for (List<ButtonWidget> r : list) r.sort((a, b) -> Integer.compare(a.getX(), b.getX()));
        List<ButtonWidget> last = list.remove(list.size() - 1); // Disconnect / Save and Quit stays at the bottom

        List<ButtonWidget> extras = new ArrayList<>();
        for (Custom c : custom()) {
            if (c.label == null || c.label.isBlank()) continue;
            ButtonWidget b = ButtonWidget.builder(Text.literal(c.label), x -> run(mc, c)).dimensions(0, 0, 10, 10).build();
            adder.accept(b); extras.add(b);
        }
        for (Object[] a : api) {
            ButtonWidget b = ButtonWidget.builder(Text.literal((String) a[0]), x -> ((Runnable) a[1]).run()).dimensions(0, 0, 10, 10).build();
            adder.accept(b); extras.add(b);
        }
        for (int i = 0; i < extras.size(); i += 2) {
            List<ButtonWidget> r = new ArrayList<>();
            r.add(extras.get(i));
            if (i + 1 < extras.size()) r.add(extras.get(i + 1));
            list.add(r);
        }
        list.add(last);

        float k = k(mc);
        int uw = uw(mc), uh = uh(mc);
        int total = list.size();
        boolean cp = uh < 290 || total * 29 + 90 > uh;
        int bw = cp ? 200 : 220, bh = cp ? 18 : 24, gap = cp ? 4 : 5;
        int ls = cp ? 30 : 48, logoBlock = ls + (cp ? 22 : 36);
        int stack = total * (bh + gap) - gap;
        int top = Math.max(logoBlock + 6, (uh - stack + logoBlock) / 2);
        int cx = uw / 2;
        for (int r = 0; r < total; r++) {
            List<ButtonWidget> row = list.get(r);
            int y = top + r * (bh + gap);
            int n = row.size(), w = (bw - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                ButtonWidget b = row.get(i);
                int x = cx - bw / 2 + i * (w + gap);
                b.setPosition(Math.round(x * k), Math.round(y * k));
                b.setDimensions(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(bh * k)));
                all.add(b);
            }
        }
        primary = list.get(0).get(0);

        editButton = ButtonWidget.builder(Text.literal("+"), x -> mc.setScreen(new PauseButtonsScreen(s)))
                .dimensions(Math.round((uw - 30) * k), Math.round(8 * k), Math.round(22 * k), Math.round(22 * k)).build();
        adder.accept(editButton);
    }

    static void push(DrawContext c, float k) { c.getMatrices().pushMatrix(); c.getMatrices().scale(k, k); }
    static void pop(DrawContext c) { c.getMatrices().popMatrix(); }

    // ---- drawing ---------------------------------------------------------------------------------------
    public static void render(Screen s, TextRenderer tr, DrawContext c, int mx, int my) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int uiS = uiScale(mc);
        float k = k(mc);
        int uw = uw(mc), uh = uh(mc);
        Ui.res = uiS; Ui.unitPx = uiS;
        push(c, k);
        if (BlueMenuConfig.theme() == 0) c.fill(0, 0, uw + 4, uh + 4, 0x99070A12);
        else BlueTitleScreen.paintTheme(c, BlueMenuConfig.theme(), 0, 0, uw, uh);

        int minY = Integer.MAX_VALUE;
        for (ButtonWidget b : all) minY = Math.min(minY, Math.round(b.getY() / k));
        if (minY != Integer.MAX_VALUE) {
            boolean cp = uh < 290;
            int ls = cp ? 30 : 48, cx = uw / 2;
            int ly = minY - ls - (cp ? 22 : 36) - 10;
            Ui.logo(c, cx - ls / 2, ly, ls);
            String name = "BLUE CLIENT";
            int wy = ly + ls + (cp ? 3 : 6);
            Ui.brand(c, tr, name, cx - Ui.brandWidth(tr, name) / 2 + 1, wy + 2, 0x55000000);
            Ui.brand(c, tr, name, cx - Ui.brandWidth(tr, name) / 2, wy, Ui.TEXT);
        }

        for (ButtonWidget b : all) {
            int x = Math.round(b.getX() / k), y = Math.round(b.getY() / k), w = Math.round(b.getWidth() / k), h = Math.round(b.getHeight() / k);
            boolean hov = b.active && (b.isFocused() || (mx >= b.getX() && my >= b.getY() && mx < b.getX() + b.getWidth() && my < b.getY() + b.getHeight()));
            boolean prim = b == primary;
            int fill = !b.active ? Ui.CARD : prim ? (hov ? Ui.ACCENT : Ui.ACCENT_DARK) : (hov ? Ui.CARD_HOVER : Ui.CARD);
            Ui.card(c, x, y, w, h, 6, fill, prim ? Ui.ACCENT : (hov ? Ui.ACCENT : Ui.PANEL_EDGE));
            Ui.label(c, tr, b.getMessage().getString(), x, y, w, h, b.active ? Ui.TEXT : Ui.MUTED);
        }
        if (editButton != null) {
            int x = Math.round(editButton.getX() / k), y = Math.round(editButton.getY() / k), w = Math.round(editButton.getWidth() / k), h = Math.round(editButton.getHeight() / k);
            boolean hov = mx >= editButton.getX() && my >= editButton.getY() && mx < editButton.getX() + editButton.getWidth() && my < editButton.getY() + editButton.getHeight();
            Ui.card(c, x, y, w, h, 6, hov ? Ui.CARD_HOVER : Ui.CARD, hov ? Ui.ACCENT : Ui.PANEL_EDGE);
            Ui.label(c, tr, "+", x, y, w, h, Ui.TEXT);
        }
        pop(c);
        Ui.res = 1; Ui.unitPx = 0;
    }
}


