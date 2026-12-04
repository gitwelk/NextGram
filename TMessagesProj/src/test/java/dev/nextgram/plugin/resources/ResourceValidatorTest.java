package dev.nextgram.plugin.resources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.FontRole;
import dev.nextgram.plugin.v1.host.HapticRole;
import dev.nextgram.plugin.v1.host.MotionRole;
import dev.nextgram.plugin.v1.host.ResourceKind;
import dev.nextgram.plugin.v1.host.SoundRole;
import dev.nextgram.plugin.v1.host.WallpaperSpec;

public class ResourceValidatorTest {

    @Test
    public void acceptsSupportedFontSignatures() {
        for (byte[] magic : new byte[][]{
                {0, 1, 0, 0}, "OTTO".getBytes(), "true".getBytes(), "ttcf".getBytes()
        }) {
            MapAssets assets = new MapAssets().put("fonts/a.ttf", magic);
            AppResources resources = AppResources.builder().font(FontRole.REGULAR, "fonts/a.ttf").build();
            assertTrue(new ResourceValidator(assets).validate(resources).ok());
        }
    }

    @Test
    public void rejectsUnknownFontFormat() {
        MapAssets assets = new MapAssets().put("fonts/a.ttf", "wOFF".getBytes());
        AppResources resources = AppResources.builder().font(FontRole.BOLD, "fonts/a.ttf").build();
        ResourceValidator.Result result = new ResourceValidator(assets).validate(resources);
        assertFalse(result.ok());
        assertEquals(ResourceValidator.ERROR_CODE, result.code());
        assertEquals(ResourceKind.FONT, result.kind());
        assertEquals("BOLD", result.role());
    }

    @Test
    public void acceptsShortWavAndMp3() {
        MapAssets assets = new MapAssets()
                .put("sounds/ok.wav", wav(1))
                .put("sounds/ok.mp3", mp3(100));
        AppResources resources = AppResources.builder()
                .sound(SoundRole.NOTIFICATION, "sounds/ok.wav")
                .sound(SoundRole.REACTION, "sounds/ok.mp3")
                .build();
        assertTrue(new ResourceValidator(assets).validate(resources).ok());
    }

    @Test
    public void rejectsLongAndUnknownSoundDurations() {
        MapAssets assets = new MapAssets()
                .put("sounds/long.wav", wav(61))
                .put("sounds/unknown.ogg", new byte[]{'O', 'g', 'g', 'S', 0, 0, 0, 0});
        AppResources longWav = AppResources.builder()
                .sound(SoundRole.NOTIFICATION, "sounds/long.wav")
                .build();
        ResourceValidator.Result wavResult = new ResourceValidator(assets).validate(longWav);
        assertFalse(wavResult.ok());
        assertEquals(ResourceKind.SOUND, wavResult.kind());

        AppResources ogg = AppResources.builder()
                .sound(SoundRole.NOTIFICATION, "sounds/unknown.ogg")
                .build();
        ResourceValidator.Result oggResult = new ResourceValidator(assets).validate(ogg);
        assertFalse(oggResult.ok());
        assertEquals(ResourceKind.SOUND, oggResult.kind());
    }

    @Test
    public void validatesWallpaperDimensions() {
        MapAssets assets = new MapAssets()
                .put("wall/ok.png", png(1080, 1920))
                .put("wall/big.png", png(5000, 100));
        AppResources valid = AppResources.builder()
                .wallpaper(WallpaperSpec.asset("wall/ok.png"))
                .build();
        assertTrue(new ResourceValidator(assets).validate(valid).ok());

        AppResources big = AppResources.builder()
                .wallpaper(WallpaperSpec.asset("wall/big.png"))
                .build();
        ResourceValidator.Result result = new ResourceValidator(assets).validate(big);
        assertFalse(result.ok());
        assertEquals(ResourceKind.WALLPAPER, result.kind());
    }

    @Test
    public void acceptsValidGradientAndRejectsTooFewColors() {
        AppResources valid = AppResources.builder()
                .wallpaper(WallpaperSpec.gradient(new int[]{0xff000000, 0xffffffff}, 45))
                .build();
        assertTrue(new ResourceValidator(new MapAssets()).validate(valid).ok());

        AppResources invalid = AppResources.builder()
                .wallpaper(WallpaperSpec.gradient(new int[]{0xff000000}, 0))
                .build();
        assertFalse(new ResourceValidator(new MapAssets()).validate(invalid).ok());
    }

    @Test
    public void validatesIconsAgainstCatalogueAndSize() {
        MapAssets assets = new MapAssets()
                .put("icons/ok.png", png(512, 512))
                .put("icons/wrong.png", png(256, 256));
        AppResources valid = AppResources.builder()
                .icon("settings.icon", "icons/ok.png")
                .build();
        assertTrue(new ResourceValidator(assets).validate(valid).ok());

        AppResources wrongSize = AppResources.builder()
                .icon("settings.icon", "icons/wrong.png")
                .build();
        assertFalse(new ResourceValidator(assets).validate(wrongSize).ok());

        AppResources unknown = AppResources.builder()
                .icon("chat.action.teleport", "icons/ok.png")
                .build();
        ResourceValidator.Result result = new ResourceValidator(assets).validate(unknown);
        assertFalse(result.ok());
        assertEquals(ResourceKind.ICON, result.kind());
    }

    @Test
    public void validatesStringsAndMotionsAndHaptics() {
        AppResources valid = AppResources.builder()
                .string("app.name", "NextGram")
                .string("plugin.ui.home.title", "Home")
                .haptic(HapticRole.SUCCESS, new int[]{10, 20})
                .motion(MotionRole.NORMAL, 300, 0.25f)
                .build();
        assertTrue(new ResourceValidator(new MapAssets()).validate(valid).ok());

        AppResources markup = AppResources.builder().string("app.name", "<b>NextGram</b>").build();
        assertFalse(new ResourceValidator(new MapAssets()).validate(markup).ok());

        AppResources denied = AppResources.builder().string("login.title", "Hidden").build();
        assertFalse(new ResourceValidator(new MapAssets()).validate(denied).ok());

        AppResources haptics = AppResources.builder()
                .haptic(HapticRole.ERROR, new int[]{2000, 1})
                .build();
        assertFalse(new ResourceValidator(new MapAssets()).validate(haptics).ok());

        AppResources motion = AppResources.builder()
                .motion(MotionRole.FAST, 100, Float.NaN)
                .build();
        assertFalse(new ResourceValidator(new MapAssets()).validate(motion).ok());
    }

    @Test
    public void rejectsUnreadableAssets() {
        AppResources resources = AppResources.builder()
                .font(FontRole.REGULAR, "fonts/missing.ttf")
                .build();
        ResourceValidator.Result result = new ResourceValidator(new MapAssets()).validate(resources);
        assertFalse(result.ok());
        assertEquals(ResourceValidator.ERROR_CODE, result.code());
    }

    private static byte[] png(int width, int height) {
        byte[] bytes = new byte[25];
        bytes[0] = (byte) 0x89;
        bytes[1] = 'P';
        bytes[2] = 'N';
        bytes[3] = 'G';
        bytes[4] = 0x0d;
        bytes[5] = 0x0a;
        bytes[6] = 0x1a;
        bytes[7] = 0x0a;
        writeAscii(bytes, 12, "IHDR");
        writeBe32(bytes, 16, width);
        writeBe32(bytes, 20, height);
        return bytes;
    }

    private static byte[] wav(int seconds) {
        byte[] bytes = new byte[44];
        int dataSize = 8000 * seconds;
        writeAscii(bytes, 0, "RIFF");
        writeLe32(bytes, 4, 36L + dataSize);
        writeAscii(bytes, 8, "WAVE");
        writeAscii(bytes, 12, "fmt ");
        writeLe32(bytes, 16, 16);
        writeLe16(bytes, 20, 1);
        writeLe16(bytes, 22, 1);
        writeLe32(bytes, 24, 8000);
        writeLe32(bytes, 28, 8000);
        writeLe16(bytes, 32, 1);
        writeLe16(bytes, 34, 8);
        writeAscii(bytes, 36, "data");
        writeLe32(bytes, 40, dataSize);
        return bytes;
    }

    private static byte[] mp3(int frames) {
        byte[] bytes = new byte[417 * frames];
        bytes[0] = (byte) 0xff;
        bytes[1] = (byte) 0xfb;
        bytes[2] = (byte) 0x90;
        bytes[3] = 0;
        return bytes;
    }

    private static void writeAscii(byte[] target, int offset, String value) {
        for (int index = 0; index < value.length(); index++) {
            target[offset + index] = (byte) value.charAt(index);
        }
    }

    private static void writeLe16(byte[] target, int offset, int value) {
        target[offset] = (byte) value;
        target[offset + 1] = (byte) (value >>> 8);
    }

    private static void writeLe32(byte[] target, int offset, long value) {
        target[offset] = (byte) value;
        target[offset + 1] = (byte) (value >>> 8);
        target[offset + 2] = (byte) (value >>> 16);
        target[offset + 3] = (byte) (value >>> 24);
    }

    private static void writeBe32(byte[] target, int offset, int value) {
        target[offset] = (byte) (value >>> 24);
        target[offset + 1] = (byte) (value >>> 16);
        target[offset + 2] = (byte) (value >>> 8);
        target[offset + 3] = (byte) value;
    }

    private static final class MapAssets implements ResourceValidator.AssetSource {

        private final Map<String, byte[]> assets = new LinkedHashMap<>();

        private MapAssets put(String path, byte[] bytes) {
            assets.put(path, bytes);
            return this;
        }

        @Override
        public long size(String path) throws IOException {
            byte[] bytes = assets.get(path);
            if (bytes == null) {
                throw new IOException("missing asset");
            }
            return bytes.length;
        }

        @Override
        public byte[] read(String path, int maxBytes) throws IOException {
            byte[] bytes = assets.get(path);
            if (bytes == null) {
                throw new IOException("missing asset");
            }
            return Arrays.copyOf(bytes, Math.min(maxBytes, bytes.length));
        }
    }
}
