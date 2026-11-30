package com.blairdash.blueclient.gui;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Main-menu settings: style (Blue / Vanilla) and background theme. Stored in config/blueclient-menu.properties. */
public final class BlueMenuConfig {
    private BlueMenuConfig() { }

    public static final String[] THEMES = {"Panorama", "Midnight", "Ocean"};
    private static boolean blueMenu = true;
    private static int theme = 0;
    private static int accent = 0x3D8BFF;
    public static final int[] ACCENTS = {0x3D8BFF, 0x8B5CF6, 0xEC4899, 0xEF4444, 0xF97316, 0xEAB308, 0x22C55E, 0x14B8A6};
    private static boolean loaded;

    /** Shared by every Minecraft version/instance (same folder as the other Blue Client settings). */
    private static Path file() {
        String localAppData = System.getenv("LOCALAPPDATA");
        Path base = localAppData != null ? Path.of(localAppData) : Path.of(System.getProperty("user.home"), ".config");
        Path dir = base.resolve("BlueClient");
        try { Files.createDirectories(dir); } catch (IOException ignored) { }
        return dir.resolve("menu.properties");
    }

    /** Older builds kept this per game instance; used once as a fallback so nothing is lost. */
    private static Path legacyFile() { return FabricLoader.getInstance().getConfigDir().resolve("blueclient-menu.properties"); }

    private static void load() {
        if (loaded) return;
        loaded = true;
        Path f = file();
        if (!Files.exists(f)) f = legacyFile();
        if (!Files.exists(f)) return;
        try (Reader r = Files.newBufferedReader(f)) {
            Properties p = new Properties();
            p.load(r);
            blueMenu = !"vanilla".equals(p.getProperty("style", "blue"));
            accent = parseAccent(p.getProperty("accent")); theme = Math.max(0, Math.min(THEMES.length - 1, Integer.parseInt(p.getProperty("theme", "0").trim()))); // migrate
        } catch (IOException | NumberFormatException ignored) { }
        if (!f.equals(file())) save(); // migrate the old per-instance file to the shared one
    }

    private static void save() {
        try (Writer w = Files.newBufferedWriter(file())) {
            Properties p = new Properties();
            p.setProperty("style", blueMenu ? "blue" : "vanilla");
            p.setProperty("theme", Integer.toString(theme));
            p.setProperty("accent", String.format("#%06x", accent));
            p.store(w, "Blue Client main menu");
        } catch (IOException ignored) { }
    }

    public static boolean blueMenu() { load(); return blueMenu; }
    public static void setBlueMenu(boolean v) { load(); blueMenu = v; save(); }
    public static int theme() { load(); return theme; }
    public static void setTheme(int t) { load(); theme = t; save(); }
    private static int parseAccent(String s) {
        try { return s == null ? 0x3D8BFF : Integer.parseInt(s.trim().replace("#", ""), 16) & 0xFFFFFF; } catch (NumberFormatException e) { return 0x3D8BFF; }
    }
    /** Accent color (RGB), shared by the launcher and every Blue Client menu except the HUD. */
    public static int accent() { load(); return accent; }
    public static void setAccent(int rgb) { load(); accent = rgb & 0xFFFFFF; save(); Ui.applyAccent(); }
}
