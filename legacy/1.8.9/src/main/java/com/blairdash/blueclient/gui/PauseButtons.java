package com.blairdash.blueclient.gui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Custom pause menu buttons, kept in %LOCALAPPDATA%\BlueClient\pause_buttons.json (same file as the newer versions). */
public final class PauseButtons {
    public static final class Custom { public String label = "Button"; public int type; public String value = ""; }
    public interface Action { void run(); }

    private static final List<Custom> LIST = new ArrayList<Custom>();
    private static final List<String> API_LABELS = new ArrayList<String>();
    private static final List<Action> API_ACTIONS = new ArrayList<Action>();
    private static boolean loaded;

    private PauseButtons() {}

    private static File file() {
        String base = System.getenv("LOCALAPPDATA");
        File dir = new File(base != null ? base : System.getProperty("user.home"), "BlueClient");
        dir.mkdirs();
        return new File(dir, "pause_buttons.json");
    }

    public static synchronized List<Custom> list() {
        if (!loaded) {
            loaded = true;
            try {
                File f = file();
                if (f.exists()) {
                    List<Custom> l = new Gson().fromJson(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8), new TypeToken<List<Custom>>() {}.getType());
                    if (l != null) LIST.addAll(l);
                }
            } catch (Exception ignored) { }
        }
        return LIST;
    }

    public static synchronized void save() {
        try { Files.write(file().toPath(), new Gson().toJson(LIST).getBytes(StandardCharsets.UTF_8)); } catch (Exception ignored) { }
    }

    /** API for other mods: add a button to the pause menu. */
    public static void register(String label, Action action) { API_LABELS.add(label); API_ACTIONS.add(action); }
    public static List<String> apiLabels() { return API_LABELS; }
    public static Action apiAction(int i) { return API_ACTIONS.get(i); }
}
