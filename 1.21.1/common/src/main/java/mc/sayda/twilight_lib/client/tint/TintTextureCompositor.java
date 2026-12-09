package mc.sayda.twilight_lib.client.tint;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bakes a texture and its masks into tinted or glow textures. Tint mask alpha sets
 * how strongly the tint applies; dark glow mask pixels glow. Results are cached as
 * dynamic textures.
 */
public final class TintTextureCompositor {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DEFAULT_CACHE_SIZE = 64;
    private static final int WHITE = 0xFFFFFF;

    // Masks live in mask/tint/ and mask/glow/. Plain mask/ is the old tint folder
    private static final List<String> TINT_FOLDERS = List.of("mask/tint", "mask");
    private static final List<String> GLOW_FOLDERS = List.of("mask/glow");

    // Bake key to the dynamic texture, access-ordered for LRU eviction
    private static final Map<String, ResourceLocation> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
            int max;
            try {
                max = TwilightConfig.MAX_TINT_TEXTURE_CACHE_SIZE.get();
            } catch (Exception e) {
                max = DEFAULT_CACHE_SIZE;
            }
            if (size() > max) {
                Minecraft.getInstance().getTextureManager().release(eldest.getValue());
                return true;
            }
            return false;
        }
    };

    // Broken pairs get requested every frame, so only warn once
    private static final Set<String> WARNED_KEYS = ConcurrentHashMap.newKeySet();

    // "folder|texture" to the mask found (empty if none), looked up once per session
    private static final Map<String, Optional<ResourceLocation>> MASK_RESOLUTION_CACHE = new ConcurrentHashMap<>();

    private TintTextureCompositor() {
    }

    /**
     * Finds a texture's tint mask in mask/tint/, dropping trailing _parts from the
     * name until one exists (kitsune_ears_black, kitsune_ears, kitsune).
     */
    public static Optional<ResourceLocation> resolveMask(ResourceLocation texture) {
        return resolve(texture, TINT_FOLDERS);
    }

    /** Finds a texture's glow mask in mask/glow/, named the same way as tint masks. */
    public static Optional<ResourceLocation> resolveGlowMask(ResourceLocation texture) {
        return resolve(texture, GLOW_FOLDERS);
    }

    private static Optional<ResourceLocation> resolve(ResourceLocation texture, List<String> folders) {
        if (texture == null) {
            return Optional.empty();
        }
        return MASK_RESOLUTION_CACHE.computeIfAbsent(folders.get(0) + "|" + texture,
                k -> discoverMask(texture, folders));
    }

    private static Optional<ResourceLocation> discoverMask(ResourceLocation texture, List<String> folders) {
        var resourceManager = Minecraft.getInstance().getResourceManager();
        String path = texture.getPath();
        int lastSlash = path.lastIndexOf('/');
        String dir = lastSlash >= 0 ? path.substring(0, lastSlash) : "";
        String fileName = lastSlash >= 0 ? path.substring(lastSlash + 1) : path;
        int dot = fileName.lastIndexOf('.');
        String candidateBase = dot >= 0 ? fileName.substring(0, dot) : fileName;
        String ext = dot >= 0 ? fileName.substring(dot) : "";

        while (true) {
            for (String folder : folders) {
                ResourceLocation candidate = ResourceLocation.fromNamespaceAndPath(texture.getNamespace(),
                        dir + "/" + folder + "/" + candidateBase + ext);
                if (resourceManager.getResource(candidate).isPresent()) {
                    return Optional.of(candidate);
                }
            }
            int underscore = candidateBase.lastIndexOf('_');
            if (underscore < 0) {
                return Optional.empty();
            }
            candidateBase = candidateBase.substring(0, underscore);
        }
    }

    /**
     * Returns a {@link ResourceLocation} to bind for the given base texture with
     * the mask/tint applied. Falls back to {@code base} unchanged if no mask is
     * given, the tint is the default (white, i.e. a no-op), or compositing fails.
     */
    public static synchronized ResourceLocation getOrCreate(ResourceLocation base, ResourceLocation mask,
            int tintRGB) {
        if (base == null) {
            return base;
        }
        int tint = tintRGB & 0x00FFFFFF;
        if (mask == null || tint == WHITE) {
            return base;
        }

        String key = base + "|" + mask + "|" + Integer.toHexString(tint);
        ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        ResourceLocation composited = composite(base, null, mask, tint, key, "dynamic/tint/");
        if (composited == null) {
            return base;
        }
        CACHE.put(key, composited);
        return composited;
    }

    /**
     * Returns the glow texture for a base texture: the base colors where the glow
     * mask is dark, black everywhere else, for drawing with additive blending like
     * spider eyes. The tint mask, if given, is baked in too. Null if baking fails.
     */
    public static synchronized ResourceLocation getOrCreateGlow(ResourceLocation base, ResourceLocation glowMask,
            ResourceLocation tintMask, int tintRGB) {
        if (base == null || glowMask == null) {
            return null;
        }
        int tint = tintRGB & 0x00FFFFFF;
        if (tint == WHITE) {
            tintMask = null;
        }

        String key = "glow|" + base + "|" + glowMask + "|" + tintMask + "|" + Integer.toHexString(tint);
        ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        ResourceLocation composited = composite(base, glowMask, tintMask, tint, key, "dynamic/glow/");
        if (composited != null) {
            CACHE.put(key, composited);
        }
        return composited;
    }

    // Bakes base with an optional tint mask and an optional glow mask
    private static ResourceLocation composite(ResourceLocation base, ResourceLocation glowMask,
            ResourceLocation tintMask, int tint, String key, String folder) {
        try (NativeImage baseImg = readImage(base);
                NativeImage tintImg = readImage(tintMask);
                NativeImage glowImg = readImage(glowMask)) {
            if (!sameSize(baseImg, tintImg, base, tintMask, key) || !sameSize(baseImg, glowImg, base, glowMask, key)) {
                return null;
            }

            // NativeImage pixels are ABGR, while our tints are 0xRRGGBB
            float tr = ((tint >> 16) & 0xFF) / 255.0F;
            float tg = ((tint >> 8) & 0xFF) / 255.0F;
            float tb = (tint & 0xFF) / 255.0F;

            int width = baseImg.getWidth();
            int height = baseImg.getHeight();
            NativeImage result = new NativeImage(width, height, false);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int basePixel = baseImg.getPixelRGBA(x, y);
                    int a = (basePixel >> 24) & 0xFF;
                    int b = (basePixel >> 16) & 0xFF;
                    int g = (basePixel >> 8) & 0xFF;
                    int r = basePixel & 0xFF;

                    if (tintImg != null) {
                        float strength = ((tintImg.getPixelRGBA(x, y) >> 24) & 0xFF) / 255.0F; // mask alpha
                        r = lerpChannel(r, tr, strength);
                        g = lerpChannel(g, tg, strength);
                        b = lerpChannel(b, tb, strength);
                    }

                    if (glowImg != null) {
                        // Additive blending ignores alpha, so non-glowing pixels have to be black
                        float glow = glowStrength(glowImg.getPixelRGBA(x, y)) * (a / 255.0F);
                        r = Math.round(r * glow);
                        g = Math.round(g * glow);
                        b = Math.round(b * glow);
                        a = 255;
                    }

                    result.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
                }
            }

            DynamicTexture texture = new DynamicTexture(result);
            texture.upload();

            ResourceLocation dynamicLocation = ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID,
                    folder + hash(key));
            Minecraft.getInstance().getTextureManager().register(dynamicLocation, texture);
            return dynamicLocation;
        } catch (IOException e) {
            warnOnce(key, "Or, what. Failed to bake texture {} with its masks: {}", base, e.getMessage());
            return null;
        }
    }

    private static NativeImage readImage(ResourceLocation location) throws IOException {
        if (location == null) {
            return null;
        }
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(location)) {
            return NativeImage.read(stream);
        }
    }

    private static boolean sameSize(NativeImage baseImg, NativeImage maskImg, ResourceLocation base,
            ResourceLocation mask, String key) {
        if (maskImg == null
                || (baseImg.getWidth() == maskImg.getWidth() && baseImg.getHeight() == maskImg.getHeight())) {
            return true;
        }
        warnOnce(key, "Or, what. Mask {} ({}x{}) doesn't match base texture {} ({}x{}), skipping mask",
                mask, maskImg.getWidth(), maskImg.getHeight(), base, baseImg.getWidth(), baseImg.getHeight());
        return false;
    }

    // Dark, opaque pixels glow fully; white or transparent ones don't glow
    private static float glowStrength(int maskPixel) {
        float alpha = ((maskPixel >> 24) & 0xFF) / 255.0F;
        int b = (maskPixel >> 16) & 0xFF;
        int g = (maskPixel >> 8) & 0xFF;
        int r = maskPixel & 0xFF;
        float brightness = (0.299F * r + 0.587F * g + 0.114F * b) / 255.0F;
        return alpha * (1.0F - brightness);
    }

    private static int lerpChannel(int channel, float tintChannel, float strength) {
        float tinted = channel * tintChannel;
        float value = channel + (tinted - channel) * strength;
        return Math.max(0, Math.min(255, Math.round(value)));
    }

    private static String hash(String key) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hashed = digest.digest(key.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8 && i < hashed.length; i++) {
                sb.append(String.format("%02x", hashed[i]));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(key.hashCode());
        }
    }

    private static void warnOnce(String key, String format, Object... args) {
        if (WARNED_KEYS.add(key)) {
            LOGGER.warn(format, args);
        }
    }

    /** Frees every cached texture. Called on disconnect and level unload. */
    public static synchronized void clearAll() {
        var textureManager = Minecraft.getInstance().getTextureManager();
        for (ResourceLocation rl : CACHE.values()) {
            textureManager.release(rl);
        }
        CACHE.clear();
        WARNED_KEYS.clear();
        MASK_RESOLUTION_CACHE.clear();
    }
}
