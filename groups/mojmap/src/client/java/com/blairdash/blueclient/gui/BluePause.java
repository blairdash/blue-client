package com.blairdash.blueclient.gui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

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

    static void run(Minecraft mc, Custom c) {
        try {
            String v = c.value == null ? "" : c.value.trim();
            if (v.isEmpty()) return;
            switch (c.type) {
                case 0 -> AccountManager.openUrl(v.startsWith("http") ? v : "https://" + v);
                case 1 -> { if (mc.player != null) mc.player.connection.sendCommand(v.startsWith("/") ? v.substring(1) : v); mc.gui.setScreen(null); }
                default -> { if (mc.player != null) mc.player.connection.sendChat(v); mc.gui.setScreen(null); }
            }
        } catch (Exception ignored) { }
    }

    // ---- layout ----------------------------------------------------------------------------------------
    private static int gs(Minecraft mc) { return Math.max(1, (int) Math.round(mc.getWindow().getGuiScale())); }
    private static int uiScale(Minecraft mc) {
        int fh = mc.getWindow().getHeight();
        int s = Math.max(1, Math.round(fh / 540f));
        return (s < 2 && fh >= 440) ? 2 : s;
    }
    private static float k(Minecraft mc) { return uiScale(mc) / (float) gs(mc); }
    private static int uw(Minecraft mc) { return mc.getWindow().getWidth() / uiScale(mc); }
    private static int uh(Minecraft mc) { return mc.getWindow().getHeight() / uiScale(mc); }

    private static Button editButton;
    private static final List<Button> all = new ArrayList<>();
    private static Button primary;

    /** Re-lays out the screen's buttons. {@code adder} must be the screen's addDrawableChild. */
    public static void layout(Screen s, Minecraft mc, Consumer<Button> adder) {
        all.clear();
        List<Button> vanilla = new ArrayList<>();
        for (GuiEventListener e : s.children()) if (e instanceof Button b) vanilla.add(b);
        if (vanilla.isEmpty()) return;

        // rows as vanilla laid them out (same y = same row), top to bottom
        TreeMap<Integer, List<Button>> rows = new TreeMap<>();
        for (Button b : vanilla) rows.computeIfAbsent(b.getY(), y -> new ArrayList<>()).add(b);
        List<List<Button>> list = new ArrayList<>(rows.values());
        for (List<Button> r : list) r.sort((a, b) -> Integer.compare(a.getX(), b.getX()));
        List<Button> last = list.remove(list.size() - 1); // Disconnect / Save and Quit stays at the bottom

        List<Button> extras = new ArrayList<>();
        for (Custom c : custom()) {
            if (c.label == null || c.label.isBlank()) continue;
            Button b = Button.builder(Component.literal(c.label), x -> run(mc, c)).bounds(0, 0, 10, 10).build();
            adder.accept(b); extras.add(b);
        }
        for (Object[] a : api) {
            Button b = Button.builder(Component.literal((String) a[0]), x -> ((Runnable) a[1]).run()).bounds(0, 0, 10, 10).build();
            adder.accept(b); extras.add(b);
        }
        for (int i = 0; i < extras.size(); i += 2) {
            List<Button> r = new ArrayList<>();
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
            List<Button> row = list.get(r);
            int y = top + r * (bh + gap);
            int n = row.size(), w = (bw - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                Button b = row.get(i);
                int x = cx - bw / 2 + i * (w + gap);
                b.setX(Math.round(x * k)); b.setY(Math.round(y * k));
                b.setSize(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(bh * k)));
                all.add(b);
            }
        }
        primary = list.get(0).get(0);

        editButton = Button.builder(Component.literal("+"), x -> mc.gui.setScreen(new PauseButtonsScreen(s)))
                .bounds(Math.round((uw - 30) * k), Math.round(8 * k), Math.round(22 * k), Math.round(22 * k)).build();
        adder.accept(editButton);
    }

    static void push(GuiGraphicsExtractor c, float k) { c.pose().pushMatrix(); c.pose().scale(k, k); }
    static void pop(GuiGraphicsExtractor c) { c.pose().popMatrix(); }

    // ---- drawing ---------------------------------------------------------------------------------------
    public static void render(Screen s, Font tr, GuiGraphicsExtractor c, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        int uiS = uiScale(mc);
        float k = k(mc);
        int uw = uw(mc), uh = uh(mc);
        Ui.res = uiS; Ui.unitPx = uiS;
        push(c, k);
        if (BlueMenuConfig.theme() == 0) c.fill(0, 0, uw + 4, uh + 4, 0x99070A12);
        else BlueTitleScreen.paintTheme(c, BlueMenuConfig.theme(), 0, 0, uw, uh);

        int minY = Integer.MAX_VALUE;
        for (Button b : all) minY = Math.min(minY, Math.round(b.getY() / k));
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

        for (Button b : all) {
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



