package com.blairdash.blueclient.features;

import com.blairdash.blueclient.ModConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Reads the settings other clients keep on disk (Lunar Client, Badlion, Feather, Dawn) and applies what Blue Client
 * has an equivalent for: which mods are on, plus the crosshair. Nothing is ever written to the other client's files.
 * No Minecraft types here.
 */
public final class ClientImporter {
    private ClientImporter() { }

    public static final class Profile {
        public final String name;
        final Path path;
        final String kind;
        Profile(String name, Path path, String kind) { this.name = name; this.path = path; this.kind = kind; }
    }

    public static final class Source {
        public final String id, name;
        public final List<Profile> profiles = new ArrayList<>();
        Source(String id, String name) { this.id = id; this.name = name; }
    }

    // ---- finding the other clients ------------------------------------------------------------
    private static boolean win() { return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win"); }
    private static boolean mac() { return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"); }
    private static Path home() { return Paths.get(System.getProperty("user.home")); }
    private static Path roaming() {
        if (win()) { String a = System.getenv("APPDATA"); return a != null ? Paths.get(a) : home().resolve("AppData/Roaming"); }
        return mac() ? home().resolve("Library/Application Support") : home().resolve(".config");
    }
    private static Path mcDir() { return win() ? roaming().resolve(".minecraft") : mac() ? roaming().resolve("minecraft") : home().resolve(".minecraft"); }

    private static List<Path> list(Path dir) {
        if (!Files.isDirectory(dir)) return Collections.<Path>emptyList();
        try (Stream<Path> s = Files.list(dir)) { List<Path> l = new ArrayList<>(); s.sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT))).forEach(l::add); return l; }
        catch (Exception e) { return Collections.<Path>emptyList(); }
    }

    private static void featherProfiles(Source src, Path featherDir, String prefix) {
        for (Path p : list(featherDir.resolve("configuration").resolve("profiles"))) {
            String n = p.getFileName().toString();
            if (n.endsWith(".json") && !n.endsWith(".bak")) src.profiles.add(new Profile(prefix + n.substring(0, n.length() - 5), p, "feather"));
        }
    }

    /** Lunar Client, Badlion, Feather and Dawn, each with the profiles found on this computer (possibly none). */
    public static List<Source> detect() {
        List<Source> out = new ArrayList<>();
        Source lunar = new Source("lunar", "Lunar Client");
        for (Path d : list(home().resolve(".lunarclient").resolve("settings").resolve("game"))) {
            if (Files.isRegularFile(d.resolve("mods.json"))) lunar.profiles.add(new Profile(d.getFileName().toString(), d.resolve("mods.json"), "lunar"));
        }
        out.add(lunar);
        Source bl = new Source("badlion", "Badlion");
        for (Path p : list(mcDir().resolve("BLClient-Mod-Profiles"))) {
            String n = p.getFileName().toString();
            if (n.endsWith(".zip")) bl.profiles.add(new Profile(n.substring(0, n.length() - 4), p, "badlion"));
        }
        out.add(bl);
        Source fe = new Source("feather", "Feather");
        featherProfiles(fe, mcDir().resolve("feather"), "");
        out.add(fe);
        Source dawn = new Source("dawn", "Dawn");
        for (Path root : new Path[] { roaming().resolve(".dawn"), home().resolve(".dawn") }) {
            for (Path prof : list(root.resolve("profiles"))) featherProfiles(dawn, prof.resolve(".minecraft").resolve("feather"), prof.getFileName() + " / ");
            if (!dawn.profiles.isEmpty()) break;
        }
        out.add(dawn);
        return out;
    }

    // ---- what each client calls things -------------------------------------------------------
    private static final Set<String> EXTRA = new HashSet<String>(Arrays.asList("item_counter", "day_counter", "stopwatch", "playtime", "server_address", "saturation", "waila", "pack_display", "damage_tint", "waypoints", "tnt_countdown", "horse_stats", "momentum", "mob_size", "nick_hider", "kill_sounds", "audio_subtitles"));
    private static final Map<String, Consumer<Boolean>> TARGETS = new HashMap<>();
    private static void t(String k, Consumer<Boolean> c) { TARGETS.put(k, c); }
    private static void info(String k, int i) { t(k, v -> ModConfig.infoEnabled[i] = v); }
    static {
        t("fps", v -> ModConfig.cpsFpsHudEnabled = v);
        t("coords", v -> ModConfig.coordinatesHudEnabled = v);
        t("keystrokes", v -> ModConfig.keystrokesEnabled = v);
        t("potion", v -> ModConfig.potionHudEnabled = v);
        t("armor", v -> ModConfig.armorHudEnabled = v);
        t("zoom", v -> ModConfig.zoomEnabled = v);
        t("sprint", v -> ModConfig.toggleSprint = v);
        t("sneak", v -> ModConfig.toggleSneak = v);
        t("freelook", v -> ModConfig.freelookEnabled = v);
        t("hitbox", v -> ModConfig.hitboxesEnabled = v);
        t("motionblur", v -> ModConfig.motionBlurEnabled = v);
        t("fullbright", v -> ModConfig.fullbrightEnabled = v);
        t("time", v -> ModConfig.timeChangerEnabled = v);
        t("weather", v -> ModConfig.clearWeatherEnabled = v);
        t("crosshair", v -> ModConfig.customCrosshairEnabled = v);
        info("ping", 0); info("memory", 1); info("clock", 2); info("direction", 3); info("combo", 4); info("reach", 5);
    }

    private static final Map<String, String> LUNAR = new HashMap<String, String>(), FEATHER = new HashMap<String, String>(), BADLION = new HashMap<String, String>();
    private static void fill(Map<String, String> map, String[][] rows) { for (String[] r : rows) map.put(r[0], r[1]); }
    static {
        fill(LUNAR, new String[][] { { "FPS", "fps" }, { "CPS", "fps" }, { "KEYSTROKES", "keystrokes" }, { "COORDINATES", "coords" }, { "POTION_EFFECTS", "potion" },
            { "ARMORSTATUS", "armor" }, { "ZOOM", "zoom" }, { "FREELOOK", "freelook" }, { "HITBOX", "hitbox" }, { "MOTION_BLUR", "motionblur" },
            { "TIME_CHANGER", "time" }, { "WEATHER_CHANGER", "weather" }, { "CROSSHAIR", "crosshair" }, { "PING", "ping" }, { "MEMORY", "memory" },
            { "CLOCK", "clock" }, { "DIRECTION_HUD", "direction" }, { "COMBO", "combo" }, { "REACH_DISPLAY", "reach" },
            { "ITEM_COUNTER", "mod:item_counter" }, { "COOLDOWNS", "mod:cooldowns" }, { "SATURATION", "mod:saturation" }, { "SERVER_ADDRESS", "mod:server_address" },
            { "DAY_COUNTER", "mod:day_counter" }, { "STOPWATCH", "mod:stopwatch" }, { "PLAYTIME", "mod:playtime" }, { "TOTEM_COUNTER", "mod:totem_counter" },
            { "TNT_COUNTDOWN", "mod:tnt_countdown" }, { "ITEM_TRACKER", "mod:item_tracker" }, { "WAYPOINTS", "mod:waypoints" }, { "NICK_HIDER", "mod:nick_hider" },
            { "MOMENTUM", "mod:momentum" }, { "PACK_DISPLAY", "mod:pack_display" }, { "SNAPLOOK", "mod:snaplook" }, { "HIT_COLOR", "mod:hit_color" },
            { "DAMAGE_TINT", "mod:damage_tint" }, { "MOB_SIZE", "mod:mob_size" }, { "WAILA", "mod:waila" }, { "HORSE_STATS", "mod:horse_stats" },
            { "MENU_BLUR", "mod:menu_blur" }, { "SHULKER_PREVIEW", "mod:shulker_preview" }, { "KILL_SOUNDS", "mod:kill_sounds" }, { "ATTACK_INDICATOR", "mod:attack_indicator" },
            { "F3_DISPLAY", "mod:mini_f3" }, { "AUDIO_SUBTITLES", "mod:audio_subtitles" }, { "PARTICLE_CHANGER", "mod:particle_changer" }, { "TEAM_VIEW", "mod:team_view" } });
        fill(FEATHER, new String[][] { { "fps", "fps" }, { "cps", "fps" }, { "keystrokes", "keystrokes" }, { "coordinates", "coords" }, { "potionEffects", "potion" },
            { "armorStatus", "armor" }, { "zoom", "zoom" }, { "toggleSprint", "sprint" }, { "hitbox", "hitbox" }, { "motionBlur", "motionblur" },
            { "brightness", "fullbright" }, { "timeChanger", "time" }, { "weatherchanger", "weather" }, { "crosshair", "crosshair" }, { "ping", "ping" },
            { "systemresources", "memory" }, { "direction", "direction" }, { "comboDisplay", "combo" }, { "reachDisplay", "reach" }, { "perspective", "freelook" },
            { "itemCounter", "mod:item_counter" }, { "saturation", "mod:saturation" }, { "serverAddress", "mod:server_address" }, { "playtime", "mod:playtime" },
            { "totem", "mod:totem_counter" }, { "tnttimer", "mod:tnt_countdown" }, { "stopwatch1", "mod:stopwatch" }, { "waypoints", "mod:waypoints" },
            { "nickHider", "mod:nick_hider" }, { "packdisplay", "mod:pack_display" }, { "snaplook", "mod:snaplook" }, { "horses", "mod:horse_stats" },
            { "customf3", "mod:mini_f3" }, { "shulkertooltips", "mod:shulker_preview" }, { "attackIndicator", "mod:attack_indicator" } });
        fill(BADLION, new String[][] { { "showFPS", "fps" }, { "showCPS", "fps" }, { "keyStroke", "keystrokes" }, { "coordinates", "coords" }, { "potionStatus", "potion" },
            { "armorStatus", "armor" }, { "zoom", "zoom" }, { "toggleSprint", "sprint" }, { "toggleSneak", "sneak" }, { "hitboxes", "hitbox" }, { "motionBlur", "motionblur" },
            { "fullbright", "fullbright" }, { "timeChanger", "time" }, { "weatherChanger", "weather" }, { "crosshair", "crosshair" }, { "showPing", "ping" },
            { "memoryDisplay", "memory" }, { "clock", "clock" }, { "showDirection", "direction" }, { "comboCounter", "combo" }, { "reachDisplay", "reach" }, { "perspective", "freelook" },
            { "itemCounter", "mod:item_counter" }, { "saturation", "mod:saturation" }, { "serverAddress", "mod:server_address" }, { "tntTime", "mod:tnt_countdown" },
            { "stopwatch", "mod:stopwatch" }, { "waypoints", "mod:waypoints" }, { "nickHider", "mod:nick_hider" }, { "resourcePackDisplay", "mod:pack_display" },
            { "hitColor", "mod:hit_color" }, { "damageTint", "mod:damage_tint" }, { "itemTracker", "mod:item_tracker" } });
    }

    // ---- applying ------------------------------------------------------------------------------
    private static final class Report {
        int toggled; final List<String> notes = new ArrayList<>();
    }

    private static void enable(Report r, String key, boolean on) {
        if (key == null) return;
        if (key.startsWith("mod:")) {
            String id = key.substring(4);
            if (!EXTRA.contains(id)) return;
            ModConfig.extraEnabled.put(id, on);
        } else {
            Consumer<Boolean> c = TARGETS.get(key);
            if (c == null) return;
            c.accept(on);
        }
        r.toggled++;
    }

    private static boolean truthy(JsonElement e) {
        if (e == null || e.isJsonNull()) return false;
        try { return e.getAsBoolean(); } catch (Exception ex) { return e.getAsString().equalsIgnoreCase("true"); }
    }
    private static JsonObject obj(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonObject() ? o.getAsJsonObject(k) : null; }
    private static String str(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : null; }
    private static double num(JsonObject o, String k, double d) {
        if (o == null || !o.has(k)) return d;
        try {
            JsonElement e = o.get(k);
            if (e.isJsonObject() && e.getAsJsonObject().has("value")) e = e.getAsJsonObject().get("value");
            return e.getAsDouble();
        } catch (Exception ex) { return d; }
    }
    private static boolean flag(JsonObject o, String k, boolean d) {
        if (o == null || !o.has(k)) return d;
        JsonElement e = o.get(k);
        if (e.isJsonObject() && e.getAsJsonObject().has("value")) e = e.getAsJsonObject().get("value");
        return truthy(e);
    }
    private static int rgba(int r, int g, int b, int a) { return ((a & 255) << 24) | ((r & 255) << 16) | ((g & 255) << 8) | (b & 255); }

    /** Applies one profile; returns a short summary for the screen. */
    public static String apply(Profile p) {
        Report r = new Report();
        try {
            switch (p.kind) {
                case "lunar": lunar(r, p.path); break;
                case "badlion": badlion(r, p.path); break;
                default: feather(r, p.path); break;
            }
            CrosshairData.save();
        } catch (Exception e) {
            return "Could not read this profile (" + e.getClass().getSimpleName() + ")";
        }
        StringBuilder sb = new StringBuilder("Imported " + p.name + ": " + r.toggled + " mod toggle" + (r.toggled == 1 ? "" : "s"));
        for (String n : r.notes) sb.append(", ").append(n);
        return sb.toString();
    }

    private static JsonObject readJson(Path f) throws Exception {
        return new JsonParser().parse(new String(Files.readAllBytes(f), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    // Lunar Client: mods.json, one object per mod
    private static void lunar(Report r, Path file) throws Exception {
        JsonObject root = readJson(file);
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            if (!e.getValue().isJsonObject()) continue;
            JsonObject o = e.getValue().getAsJsonObject();
            if (o.has("enabled")) enable(r, LUNAR.get(e.getKey()), truthy(o.get("enabled")));
        }
        JsonObject ch = obj(root, "CROSSHAIR");
        if (ch != null) {
            String[] keys = { "CROSSHAIR_NORMAL", "CROSSHAIR_FRIENDLY", "CROSSHAIR_ENEMY" };
            String[] names = { "normal", "friendly", "enemy" };
            for (int i = 0; i < 3; i++) {
                JsonObject c = obj(ch, keys[i]);
                if (c == null) continue;
                JsonObject opt = obj(c, "options");
                String pre = CrosshairData.PREFIX[i];
                CrosshairData.setBool(pre + "vanilla_blending", opt == null || !opt.has("crosshairColorVanilla") || truthy(opt.get("crosshairColorVanilla")));
                int color = i == 2 ? 0xFFFF5555 : 0xFFFFFFFF;
                JsonObject col = obj(opt, "color");
                if (col != null && col.has("value")) color = col.get("value").getAsInt();
                String mode = str(opt, "crosshairMode");
                String code = str(c, "customCrosshair");
                if (mode != null && mode.toLowerCase(Locale.ROOT).contains("custom") && code != null && CrosshairShare.importLunar(code, i, color)) {
                    r.notes.add(names[i] + " pixel crosshair");
                } else if (opt != null) {
                    CrosshairData.setCol(pre + "color", color);
                    if (opt.has("crosshairThickness")) CrosshairData.set(pre + "thickness", Math.max(1, Math.min(8, opt.get("crosshairThickness").getAsDouble())));
                    r.notes.add(names[i] + " crosshair style");
                }
                if (i == 1 && truthy(c.get("enabled"))) CrosshairData.setBool("friendly", true);
                if (i == 2 && truthy(c.get("enabled"))) { CrosshairData.setBool("enemy", true); ModConfig.enemyCrosshairEnabled = true; }
            }
        }
    }

    // Feather / Dawn: configuration/profiles/<name>.json, mods keyed by name with string values
    private static void feather(Report r, Path file) throws Exception {
        JsonObject root = readJson(file);
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            if (!e.getValue().isJsonObject()) continue;
            JsonObject o = e.getValue().getAsJsonObject();
            if (o.has("enabled")) enable(r, FEATHER.get(e.getKey()), truthy(o.get("enabled")));
        }
        JsonObject c = obj(root, "crosshair");
        if (c == null) return;
        try {
            String[] col = str(c, "color") != null ? str(c, "color").split("/") : null;
            if (col != null && col.length >= 5) CrosshairData.setCol("color", rgba(Integer.parseInt(col[1]), Integer.parseInt(col[2]), Integer.parseInt(col[3]), Integer.parseInt(col[4])));
            if (str(c, "thickness") != null) CrosshairData.set("thickness", Math.max(1, Math.min(8, Double.parseDouble(str(c, "thickness")))));
            if (str(c, "size2") != null) CrosshairData.set("size", Math.max(2, Math.min(40, Double.parseDouble(str(c, "size2")) * 2)));
            if (str(c, "gap") != null) CrosshairData.set("gap", Math.max(0, Math.min(12, Double.parseDouble(str(c, "gap")))));
            if (str(c, "dot") != null) CrosshairData.setBool("dot", Boolean.parseBoolean(str(c, "dot")));
            if (str(c, "outline") != null) CrosshairData.setBool("outline", Boolean.parseBoolean(str(c, "outline")));
            String type = str(c, "type");
            if (type != null) CrosshairData.set("shape", type.equals("circle") ? 1 : type.equals("square") ? 3 : type.equals("triangle") ? 4 : type.equals("dot") ? 7 : 0);
            String en = str(c, "enemyColor");
            String[] q = en == null ? null : en.split("/");
            if (q != null && q.length >= 4) {
                CrosshairData.setCol("enemy_color", rgba(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3])));
                CrosshairData.setBool("enemy", true); ModConfig.enemyCrosshairEnabled = true;
            }
            r.notes.add("crosshair style");
        } catch (NumberFormatException ignored) { }
    }

    private static int badColor(JsonObject holder, int def) {
        JsonObject c = obj(holder, "color");
        if (c == null) return def;
        return rgba((int) num(c, "red", 255), (int) num(c, "green", 255), (int) num(c, "blue", 255), (int) num(c, "alpha", 255));
    }

    // Badlion: BLClient-Mod-Profiles/<name>.zip containing data.json with one object per mod
    private static void badlion(Report r, Path zip) throws Exception {
        JsonObject root;
        try (ZipFile z = new ZipFile(zip.toFile())) {
            ZipEntry entry = z.getEntry("data.json");
            if (entry == null) throw new IllegalStateException("no data.json");
            try (InputStreamReader in = new InputStreamReader(z.getInputStream(entry), StandardCharsets.UTF_8)) { root = new JsonParser().parse(in).getAsJsonObject(); }
        }
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            if (!e.getValue().isJsonObject()) continue;
            JsonObject o = e.getValue().getAsJsonObject();
            if (o.has("enabled") && o.get("enabled").isJsonPrimitive()) enable(r, BADLION.get(e.getKey()), truthy(o.get("enabled")));
        }
        JsonObject c = obj(root, "crosshair");
        if (c == null) return;
        CrosshairData.set("size", Math.max(2, Math.min(40, num(c, "widthS", num(c, "width", 5)) * 2)));
        CrosshairData.set("height", Math.max(0, Math.min(40, num(c, "heightS", num(c, "height", 5)) * 2)));
        CrosshairData.set("gap", Math.max(0, Math.min(12, num(c, "gapS", num(c, "gap", 0)))));
        CrosshairData.set("thickness", Math.max(1, Math.min(8, num(c, "thicknessS", num(c, "thickness", 2)))));
        CrosshairData.setBool("outline", flag(c, "outline", false));
        CrosshairData.set("outline_thickness", Math.max(1, Math.min(3, num(c, "outlineThickness", 1))));
        CrosshairData.setBool("dot", flag(c, "dot", false));
        CrosshairData.set("dot_size", Math.max(1, Math.min(4, num(c, "dotSize", 1))));
        CrosshairData.setBool("dot_circle", "CIRCLE".equalsIgnoreCase(str(c, "dotType")));
        CrosshairData.setBool("show_f5", flag(c, "visibleThirdPerson", true));
        CrosshairData.set("dyn_bow", flag(c, "dynamicBow", false) ? 2 : 0);
        CrosshairData.set("dyn_attack", flag(c, "dynamicAttack", false) ? 2 : 0);
        CrosshairData.setCol("color", badColor(obj(c, "crosshairColor"), 0xFFFFFFFF));
        CrosshairData.setCol("outline_color", badColor(obj(c, "outlineColor"), 0xFF000000));
        JsonObject shift = obj(c, "shiftColor");
        if (shift != null && truthy(shift.get("enabled"))) { CrosshairData.setBool("health_shift", true); CrosshairData.set("health_threshold", Math.max(1, Math.min(20, num(c, "shiftThreshold", 5)))); }
        if (flag(c, "highlightHostile", false) || flag(c, "highlightPlayer", false)) {
            CrosshairData.setBool("enemy", true); ModConfig.enemyCrosshairEnabled = true;
            CrosshairData.setCol("enemy_color", badColor(obj(c, "hostileColor"), 0xFFFF5555));
        }
        r.notes.add("crosshair style");
    }
}
