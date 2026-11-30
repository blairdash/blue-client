package com.blairdash.blueclient.features;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Loads OptiFine capes (http://s.optifine.net/capes/NAME.png) for players, on a background thread, cached per name. */
public final class OfCapes {
    private static final Object PENDING = new Object();
    private static final Object MISSING = new Object();
    private static final Map<String, Object> CACHE = new ConcurrentHashMap<>();

    private OfCapes() {}

    /** Cape asset for this player name, or null while loading / when they have no OptiFine cape. Cheap enough to call every frame. */
    public static AssetInfo.TextureAssetInfo get(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_]{1,16}")) return null;
        String key = name.toLowerCase(Locale.ROOT);
        Object v = CACHE.get(key);
        if (v == null) {
            if (CACHE.putIfAbsent(key, PENDING) == null) {
                Thread t = new Thread(() -> load(key, name), "BlueClient-OFCape-" + key);
                t.setDaemon(true);
                t.start();
            }
            return null;
        }
        return v instanceof AssetInfo.TextureAssetInfo a ? a : null;
    }

    private static void load(String key, String name) {
        try {
            HttpURLConnection c = (HttpURLConnection) URI.create("http://s.optifine.net/capes/" + name + ".png").toURL().openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "BlueClient");
            if (c.getResponseCode() != 200) { CACHE.put(key, MISSING); return; }
            NativeImage src;
            try (InputStream in = c.getInputStream()) { src = NativeImage.read(in); }
            // OptiFine capes are 46x22 (cape + elytra); vanilla wants the same pixels in the top-left of a 64x32 sheet.
            int scale = Math.max(1, src.getWidth() / 46);
            NativeImage dst = new NativeImage(64 * scale, 32 * scale, true);
            int w = Math.min(src.getWidth(), dst.getWidth()), h = Math.min(src.getHeight(), dst.getHeight());
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) dst.setColorArgb(x, y, src.getColorArgb(x, y));
            src.close();
            Identifier tex = Identifier.of("clientmod", "textures/dyn/ofcape_" + key + ".png");
            AssetInfo.TextureAssetInfo asset = new AssetInfo.TextureAssetInfo(Identifier.of("clientmod", "dyn/ofcape_" + key));
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.execute(() -> {
                mc.getTextureManager().registerTexture(tex, new NativeImageBackedTexture(() -> "ofcape " + key, dst));
                CACHE.put(key, asset);
            });
        } catch (Throwable t) {
            CACHE.put(key, MISSING);
        }
    }
}
