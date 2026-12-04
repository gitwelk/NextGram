package dev.nextgram.plugin.resources;

import android.graphics.Typeface;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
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

        void setWallpaper(WallpaperSpec spec);

        void setChrome(int statusBarColor, int navigationBarColor, boolean lightIcons);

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
        public void setWallpaper(WallpaperSpec spec) {
        }

        @Override
        public void setChrome(int statusBarColor, int navigationBarColor, boolean lightIcons) {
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
    private final Map<FontRole, Typeface> fonts = new LinkedHashMap<>();
    private final Map<SoundRole, String> sounds = new LinkedHashMap<>();
    private final Map<String, String> icons = new LinkedHashMap<>();
    private final Map<String, String> strings = new LinkedHashMap<>();
    private final Map<HapticRole, int[]> haptics = new LinkedHashMap<>();
    private final Map<MotionRole, AppResources.Motion> motions = new LinkedHashMap<>();
    private WallpaperSpec wallpaper;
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
        Map<SoundRole, String> soundSnapshot;
        WallpaperSpec wallpaperSnapshot;
        boolean chromeSnapshot;
        int statusSnapshot;
        int navigationSnapshot;
        boolean lightSnapshot;
        synchronized (lock) {
            Map<FontRole, Typeface> previousFonts = new LinkedHashMap<>(fonts);
            fonts.clear();
            for (Map.Entry<FontRole, String> entry : resources.fonts().entrySet()) {
                Typeface typeface = typefaceForRole(state != null ? state.providerPluginId() : "", entry.getValue());
                if (typeface == null) {
                    typeface = previousFonts.get(entry.getKey());
                }
                if (typeface != null) {
                    fonts.put(entry.getKey(), typeface);
                }
            }
            sounds.clear();
            sounds.putAll(resources.sounds());
            icons.clear();
            icons.putAll(resources.icons());
            strings.clear();
            strings.putAll(resources.strings());
            haptics.clear();
            for (Map.Entry<HapticRole, int[]> entry : resources.haptics().entrySet()) {
                haptics.put(entry.getKey(), entry.getValue().clone());
            }
            motions.clear();
            motions.putAll(resources.motions());
            wallpaper = resources.wallpaper();
            hasChrome = resources.hasChrome();
            statusBarColor = resources.statusBarColor();
            navigationBarColor = resources.navigationBarColor();
            lightIcons = resources.lightIcons();
            soundSnapshot = Collections.unmodifiableMap(new LinkedHashMap<>(sounds));
            wallpaperSnapshot = wallpaper;
            chromeSnapshot = hasChrome;
            statusSnapshot = statusBarColor;
            navigationSnapshot = navigationBarColor;
            lightSnapshot = lightIcons;
        }
        soundHooks.soundsApplied(soundSnapshot);
        if (wallpaperSnapshot != null) {
            chromeHooks.setWallpaper(wallpaperSnapshot);
        }
        if (chromeSnapshot) {
            chromeHooks.setChrome(statusSnapshot, navigationSnapshot, lightSnapshot);
        }
    }

    @Override
    public void reset() {
        synchronized (lock) {
            fonts.clear();
            typefaceCache.clear();
            sounds.clear();
            icons.clear();
            strings.clear();
            haptics.clear();
            motions.clear();
            wallpaper = null;
            hasChrome = false;
            statusBarColor = 0;
            navigationBarColor = 0;
            lightIcons = false;
        }
        soundHooks.soundsReset();
        chromeHooks.reset();
    }

    public String activeIcon(String key) {
        synchronized (lock) {
            return icons.get(key);
        }
    }

    public String activeString(String key) {
        synchronized (lock) {
            return strings.get(key);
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

    private Typeface typefaceForRole(String pluginId, String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String copiedPath;
        try {
            copiedPath = copier.copy(pluginId, path);
        } catch (IOException | RuntimeException error) {
            return null;
        }
        if (copiedPath == null || copiedPath.isBlank()) {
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
