package dev.nextgram.plugin.resources;

import android.graphics.Typeface;

import org.telegram.messenger.AndroidUtilities;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.FontRole;
import dev.nextgram.plugin.v1.host.HapticRole;
import dev.nextgram.plugin.v1.host.MotionRole;
import dev.nextgram.plugin.v1.host.ResourceState;
import dev.nextgram.plugin.v1.host.SoundRole;
import dev.nextgram.plugin.v1.host.WallpaperSpec;

public final class AndroidResourceApplier implements ResourceApplier {

    public interface SoundHooks {

        void soundsApplied(Map<SoundRole, String> sounds);

        void soundsReset();
    }

    public interface ChromeHooks {

        void setWallpaper(WallpaperSpec spec, String assetPath);

        void setChrome(int statusBarColor, int navigationBarColor, boolean lightIcons);

        void resetChrome();

        void reset();
    }

    public interface AssetCopier {

        String copy(String pluginId, String assetPath) throws IOException;
    }

    private static final SoundHooks NO_SOUND_HOOKS = new SoundHooks() {
        @Override
        public void soundsApplied(Map<SoundRole, String> sounds) {
        }

        @Override
        public void soundsReset() {
        }
    };

    private static final ChromeHooks NO_CHROME_HOOKS = new ChromeHooks() {
        @Override
        public void setWallpaper(WallpaperSpec spec, String assetPath) {
        }

        @Override
        public void setChrome(int statusBarColor, int navigationBarColor, boolean lightIcons) {
        }

        @Override
        public void resetChrome() {
        }

        @Override
        public void reset() {
        }
    };

    private static final AssetCopier DIRECT_COPIER = (pluginId, assetPath) -> assetPath;

    private final Object lock = new Object();
    private final SoundHooks soundHooks;
    private final ChromeHooks chromeHooks;
    private final AssetCopier copier;
    private final Map<String, Typeface> typefaceCache = new LinkedHashMap<>();
    private final ValueOverrides<FontRole, Typeface> fonts = new ValueOverrides<>();
    private final ValueOverrides<SoundRole, String> sounds = new ValueOverrides<>();
    private final ValueOverrides<String, String> icons = new ValueOverrides<>();
    private final ValueOverrides<String, String> strings = new ValueOverrides<>();
    private final Map<HapticRole, int[]> haptics = new LinkedHashMap<>();
    private final Map<MotionRole, AppResources.Motion> motions = new LinkedHashMap<>();
    private WallpaperSpec wallpaper;
    private String wallpaperAssetPath;
    private boolean hasChrome;
    private int statusBarColor;
    private int navigationBarColor;
    private boolean lightIcons;

    public AndroidResourceApplier() {
        this(NO_SOUND_HOOKS, NO_CHROME_HOOKS, DIRECT_COPIER);
    }

    public AndroidResourceApplier(SoundHooks soundHooks, ChromeHooks chromeHooks) {
        this(soundHooks, chromeHooks, DIRECT_COPIER);
    }

    public AndroidResourceApplier(AssetCopier copier) {
        this(NO_SOUND_HOOKS, NO_CHROME_HOOKS, copier);
    }

    public AndroidResourceApplier(SoundHooks soundHooks, ChromeHooks chromeHooks, AssetCopier copier) {
        this.soundHooks = soundHooks != null ? soundHooks : NO_SOUND_HOOKS;
        this.chromeHooks = chromeHooks != null ? chromeHooks : NO_CHROME_HOOKS;
        this.copier = copier != null ? copier : DIRECT_COPIER;
    }

    @Override
    public void apply(AppResources resources, ResourceState state) {
        if (resources == null) {
            reset();
            return;
        }
        String pluginId = state != null ? state.providerPluginId() : "";
        Map<SoundRole, String> soundSnapshot;
        Map<String, String> iconSnapshot;
        WallpaperSpec wallpaperSnapshot;
        String wallpaperAssetSnapshot;
        boolean chromeSnapshot;
        boolean soundsChanged;
        boolean iconsChanged;
        int statusSnapshot;
        int navigationSnapshot;
        boolean lightSnapshot;
        synchronized (lock) {
            Map<SoundRole, String> previousSounds = sounds.snapshot();
            Map<String, String> previousIcons = icons.snapshot();
            fonts.replace(loadFonts(pluginId, resources.fonts(), fonts.snapshot()), null);
            sounds.replace(loadSounds(pluginId, resources.sounds(), previousSounds), null);
            icons.replace(loadIcons(pluginId, resources.icons(), previousIcons), null);
            strings.replace(resources.strings(), null);
            haptics.clear();
            for (Map.Entry<HapticRole, int[]> entry : resources.haptics().entrySet()) {
                haptics.put(entry.getKey(), entry.getValue().clone());
            }
            motions.clear();
            motions.putAll(resources.motions());
            String copiedWallpaper = null;
            WallpaperSpec nextWallpaper = resources.wallpaper();
            if (nextWallpaper != null && nextWallpaper.kind() == WallpaperSpec.Kind.ASSET) {
                copiedWallpaper = copyAsset(pluginId, nextWallpaper.assetPath());
                if (copiedWallpaper == null) {
                    throw new IllegalStateException("Wallpaper asset is not readable");
                }
            }
            wallpaper = nextWallpaper;
            wallpaperAssetPath = copiedWallpaper;
            hasChrome = resources.hasChrome();
            statusBarColor = resources.statusBarColor();
            navigationBarColor = resources.navigationBarColor();
            lightIcons = resources.lightIcons();
            soundSnapshot = sounds.snapshot();
            iconSnapshot = icons.snapshot();
            wallpaperSnapshot = wallpaper;
            wallpaperAssetSnapshot = wallpaperAssetPath;
            chromeSnapshot = hasChrome;
            soundsChanged = soundMappingsChanged(previousSounds, soundSnapshot);
            iconsChanged = !previousIcons.equals(iconSnapshot);
            statusSnapshot = statusBarColor;
            navigationSnapshot = navigationBarColor;
            lightSnapshot = lightIcons;
        }
        publishFonts();
        if (soundsChanged) {
            soundHooks.soundsApplied(soundSnapshot);
        }
        if (iconsChanged) {
            HostResourceResolver.clearIconCache();
        }
        chromeHooks.setWallpaper(wallpaperSnapshot, wallpaperAssetSnapshot);
        if (chromeSnapshot) {
            chromeHooks.setChrome(statusSnapshot, navigationSnapshot, lightSnapshot);
        } else {
            chromeHooks.resetChrome();
        }
    }

    @Override
    public boolean validate(AppResources resources, String pluginId) {
        if (resources == null) {
            return true;
        }
        WallpaperSpec spec = resources.wallpaper();
        if (spec == null || spec.kind() != WallpaperSpec.Kind.ASSET) {
            return true;
        }
        return copyAsset(pluginId, spec.assetPath()) != null;
    }

    @Override
    public void reset() {
        boolean hadSounds;
        synchronized (lock) {
            hadSounds = !sounds.snapshot().isEmpty();
            fonts.clear();
            typefaceCache.clear();
            sounds.clear();
            icons.clear();
            strings.clear();
            haptics.clear();
            motions.clear();
            wallpaper = null;
            wallpaperAssetPath = null;
            hasChrome = false;
            statusBarColor = 0;
            navigationBarColor = 0;
            lightIcons = false;
        }
        publishFonts();
        if (hadSounds) {
            soundHooks.soundsReset();
        }
        chromeHooks.reset();
    }

    public Typeface activeFont(FontRole role) {
        return fonts.active(role);
    }

    public String activeIcon(String key) {
        return icons.active(key);
    }

    public String activeString(String key) {
        return strings.active(key);
    }

    public String activeSound(SoundRole role) {
        return sounds.active(role);
    }

    static boolean soundMappingsChanged(
            Map<SoundRole, String> previous,
            Map<SoundRole, String> next
    ) {
        return !previous.equals(next);
    }

    public WallpaperSpec activeWallpaper() {
        synchronized (lock) {
            return wallpaper;
        }
    }

    public String activeWallpaperAssetPath() {
        synchronized (lock) {
            return wallpaperAssetPath;
        }
    }

    public int[] hapticPattern(HapticRole role) {
        synchronized (lock) {
            int[] pattern = haptics.get(role);
            return pattern != null ? pattern.clone() : new int[0];
        }
    }

    public AppResources.Motion motion(MotionRole role) {
        synchronized (lock) {
            return motions.get(role);
        }
    }

    private void publishFonts() {
        Typeface regular = fonts.active(FontRole.REGULAR);
        Typeface medium = fonts.active(FontRole.MEDIUM);
        Typeface bold = fonts.active(FontRole.BOLD);
        Typeface italic = fonts.active(FontRole.ITALIC);
        Typeface mono = fonts.active(FontRole.MONO);
        Typeface code = fonts.active(FontRole.CODE);
        AndroidUtilities.runOnUIThread(() -> {
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_REGULAR, regular);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_MEDIUM, medium);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_BOLD, bold);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_ITALIC, italic);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_MONO, mono);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_CODE, code);
        });
    }

    private Map<FontRole, Typeface> loadFonts(
            String pluginId,
            Map<FontRole, String> requested,
            Map<FontRole, Typeface> fallback
    ) {
        Map<FontRole, Typeface> loaded = new LinkedHashMap<>();
        for (Map.Entry<FontRole, String> entry : requested.entrySet()) {
            Typeface typeface = typefaceForRole(pluginId, entry.getValue());
            if (typeface == null) {
                typeface = fallback.get(entry.getKey());
            }
            if (typeface != null) {
                loaded.put(entry.getKey(), typeface);
            }
        }
        return loaded;
    }

    private Map<SoundRole, String> loadSounds(
            String pluginId,
            Map<SoundRole, String> requested,
            Map<SoundRole, String> fallback
    ) {
        Map<SoundRole, String> loaded = new LinkedHashMap<>();
        for (Map.Entry<SoundRole, String> entry : requested.entrySet()) {
            String path = copyAsset(pluginId, entry.getValue());
            if (path == null) {
                path = fallback.get(entry.getKey());
            }
            if (path != null) {
                loaded.put(entry.getKey(), path);
            }
        }
        return loaded;
    }

    private Map<String, String> loadIcons(
            String pluginId,
            Map<String, String> requested,
            Map<String, String> fallback
    ) {
        Map<String, String> loaded = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : requested.entrySet()) {
            String path = copyAsset(pluginId, entry.getValue());
            if (path == null) {
                path = fallback.get(entry.getKey());
            }
            if (path != null) {
                loaded.put(entry.getKey(), path);
            }
        }
        return loaded;
    }

    private String copyAsset(String pluginId, String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        try {
            String copied = copier.copy(pluginId, path);
            return copied != null && !copied.isBlank() ? copied : null;
        } catch (IOException | RuntimeException error) {
            return null;
        }
    }

    private Typeface typefaceForRole(String pluginId, String path) {
        String copiedPath = copyAsset(pluginId, path);
        if (copiedPath == null) {
            return null;
        }
        String cacheKey = hash(copiedPath);
        synchronized (lock) {
            Typeface cached = typefaceCache.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }
        try {
            Typeface typeface = Typeface.createFromFile(copiedPath);
            if (typeface != null) {
                synchronized (lock) {
                    if (typefaceCache.size() >= 32) {
                        typefaceCache.clear();
                    }
                    typefaceCache.put(cacheKey, typeface);
                }
            }
            return typeface;
        } catch (RuntimeException error) {
            return null;
        }
    }

    private static String hash(String path) {
        try (InputStream stream = new FileInputStream(path)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            StringBuilder builder = new StringBuilder(64);
            for (byte value : digest.digest()) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (IOException | NoSuchAlgorithmException | RuntimeException error) {
            return path;
        }
    }
}
