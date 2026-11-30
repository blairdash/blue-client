package com.blairdash.blueclient.features;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** Crosshair share codes ("BCC1." + deflated, Base64URL id=value lines), compatible with the newer versions. */
public final class CrosshairShare {
    private CrosshairShare() { }

    private static final String PREFIX = "BCC1.";
    private static final int MAX_DECODED = 262144;
    private static final Charset UTF8 = Charset.forName("UTF-8");

    private static boolean skip(String id) { return id.equals("preset") || id.equals("editor_cell"); }

    public static String export() {
        StringBuilder sb = new StringBuilder();
        for (String id : CrosshairData.ids()) {
            if (skip(id)) continue;
            double v = CrosshairData.n(id);
            if (CrosshairData.isRow(id) && v == 0) continue; // empty pixel rows
            sb.append(id).append('=');
            if (CrosshairData.kind(id) == CrosshairData.COLOR) sb.append(CrosshairData.col(id));
            else if (CrosshairData.kind(id) == CrosshairData.NUM) sb.append(v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v));
            else sb.append((long) Math.rint(v));
            sb.append('\n');
        }
        byte[] raw = sb.toString().getBytes(UTF8);
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION);
        d.setInput(raw);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    /** Applies a code; false if it is not a valid crosshair code (nothing is changed then). */
    public static boolean importCode(String code) {
        if (code == null) return false;
        code = code.trim();
        if (code.startsWith("LCCH-")) return importLunar(code, 0, CrosshairData.col("color"));
        if (!code.startsWith(PREFIX)) return false;
        String text;
        try {
            byte[] comp = Base64.getUrlDecoder().decode(code.substring(PREFIX.length()));
            Inflater inf = new Inflater();
            inf.setInput(comp);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            while (!inf.finished()) {
                int n = inf.inflate(buf);
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                out.write(buf, 0, n);
                if (out.size() > MAX_DECODED) return false;
            }
            inf.end();
            text = new String(out.toByteArray(), UTF8);
        } catch (Exception e) { return false; }
        Map<String, String> vals = new HashMap<String, String>();
        for (String line : text.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0) vals.put(line.substring(0, i), line.substring(i + 1));
        }
        if (vals.isEmpty()) return false;
        for (String id : CrosshairData.ids()) {
            if (skip(id)) continue;
            String v = vals.get(id);
            if (v == null) { if (CrosshairData.isRow(id)) CrosshairData.set(id, 0); continue; }
            try {
                if (CrosshairData.kind(id) == CrosshairData.COLOR) CrosshairData.setCol(id, Integer.parseInt(v));
                else CrosshairData.set(id, Double.parseDouble(v));
            } catch (NumberFormatException ignored) { }
        }
        return true;
    }

    /** Nearest palette entry (1-based) for an ARGB color. */
    static int paletteIndex(int argb) {
        int best = 1, bd = Integer.MAX_VALUE;
        for (int i = 0; i < CrosshairData.PALETTE.length; i++) {
            int c = CrosshairData.PALETTE[i];
            int dr = ((c >> 16) & 255) - ((argb >> 16) & 255), dg = ((c >> 8) & 255) - ((argb >> 8) & 255), db = (c & 255) - (argb & 255);
            int d = dr * dr + dg * dg + db * db;
            if (d < bd) { bd = d; best = i + 1; }
        }
        return best;
    }

    /** Imports a Lunar crosshair ("LCCH-size-payload": 1-bit bitmap, row-major, LSB first, '#' = zlib) into one profile's pixel grid. */
    public static boolean importLunar(String code, int profile, int argb) {
        if (code == null) return false;
        code = code.trim();
        if (!code.startsWith("LCCH-")) return false;
        try {
            int dash = code.indexOf('-', 5);
            int size = Integer.parseInt(code.substring(5, dash));
            String payload = code.substring(dash + 1);
            boolean packed = payload.endsWith("#");
            if (packed) payload = payload.substring(0, payload.length() - 1);
            byte[] data = Base64.getDecoder().decode(payload);
            if (packed) {
                Inflater inf = new Inflater();
                inf.setInput(data);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                while (!inf.finished()) {
                    int n = inf.inflate(buf);
                    if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                    out.write(buf, 0, n);
                    if (out.size() > MAX_DECODED) return false;
                }
                inf.end();
                data = out.toByteArray();
            }
            if (size < 1 || size > PixelCrosshair.MAX || data.length < (size * size + 7) / 8) return false;
            int grid = Math.min(PixelCrosshair.MAX, Math.max(PixelCrosshair.MIN, size % 2 == 0 ? size + 1 : size));
            CrosshairData.set("grid_size", grid);
            PixelCrosshair.clear(profile);
            int off = (grid - size) / 2, idx = paletteIndex(argb);
            for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                int i = x + y * size;
                if (((data[i / 8] >> (i % 8)) & 1) != 0) PixelCrosshair.set(profile, x + off, y + off, idx);
            }
            CrosshairData.setBool(CrosshairData.PREFIX[profile] + "custom", true);
            return true;
        } catch (Exception e) { return false; }
    }}
