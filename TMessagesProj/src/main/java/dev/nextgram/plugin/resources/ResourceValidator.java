package dev.nextgram.plugin.resources;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.FontRole;
import dev.nextgram.plugin.v1.host.HapticRole;
import dev.nextgram.plugin.v1.host.MotionRole;
import dev.nextgram.plugin.v1.host.ResourceKind;
import dev.nextgram.plugin.v1.host.SoundRole;
import dev.nextgram.plugin.v1.host.WallpaperSpec;

public final class ResourceValidator {

    public static final String ERROR_CODE = "E_RESOURCE_INVALID";

    public static final int MAX_FONT_FILES = 8;
    public static final long MAX_FONT_BYTES = 8L * 1024 * 1024;
    public static final int MAX_SOUND_FILES = 16;
    public static final long MAX_SOUND_BYTES = 5L * 1024 * 1024;
    public static final int MAX_SOUND_DURATION_SECONDS = 60;
    public static final long MAX_WALLPAPER_BYTES = 10L * 1024 * 1024;
    public static final int MAX_WALLPAPER_EDGE = 4096;
    public static final int MAX_ICON_FILES = 128;
    public static final long MAX_ICON_BYTES = 1024L * 1024;
    public static final int ICON_EDGE = 512;
    public static final int MAX_STRING_ENTRIES = 200;
    public static final int MAX_STRING_LENGTH = 2000;
    public static final int MAX_HAPTIC_ENTRIES = 16;
    public static final int MAX_HAPTIC_STEPS = 8;
    public static final long MAX_HAPTIC_DURATION_MS = 2000;
    public static final int MAX_MOTION_ENTRIES = 16;
    public static final int MAX_MOTION_DURATION_MS = 5000;
    public static final long MAX_TOTAL_ASSET_BYTES = 32L * 1024 * 1024;

    private static final int HEADER_BYTES = 256 * 1024;
    private static final float MIN_FONT_SCALE = 0.5f;
    private static final float MAX_FONT_SCALE = 2.0f;

    private static final int[] MPEG1_LAYER3_BITRATES = {
            0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0
    };
    private static final int[] MPEG2_LAYER3_BITRATES = {
            0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0
    };
    private static final int[] MPEG1_SAMPLE_RATES = {44100, 48000, 32000};
    private static final int[] MPEG2_SAMPLE_RATES = {22050, 24000, 16000};
    private static final int[] MPEG25_SAMPLE_RATES = {11025, 12000, 8000};

    public interface AssetSource {

        long size(String path) throws IOException;

        byte[] read(String path, int maxBytes) throws IOException;
    }

    public static final class Result {

        private final boolean ok;
        private final String code;
        private final String message;
        private final ResourceKind kind;
        private final String role;

        private Result(boolean ok, String code, String message, ResourceKind kind, String role) {
            this.ok = ok;
            this.code = code;
            this.message = message;
            this.kind = kind;
            this.role = role;
        }

        public static Result success() {
            return new Result(true, "", "", null, "");
        }

        public static Result failed(String code, String message, ResourceKind kind, String role) {
            return new Result(false, code, message, kind, role != null ? role : "");
        }

        public boolean ok() {
            return ok;
        }

        public String code() {
            return code;
        }

        public String message() {
            return message;
        }

        public ResourceKind kind() {
            return kind;
        }

        public String role() {
            return role;
        }
    }

    private static final class Asset {

        private final String path;
        private final long size;
        private final byte[] header;

        private Asset(String path, long size, byte[] header) {
            this.path = path;
            this.size = size;
            this.header = header;
        }
    }

    private static final class AssetResult {

        private final Asset asset;
        private final Result failure;

        private AssetResult(Asset asset, Result failure) {
            this.asset = asset;
            this.failure = failure;
        }

        private static AssetResult success(Asset asset) {
            return new AssetResult(asset, null);
        }

        private static AssetResult failure(Result failure) {
            return new AssetResult(null, failure);
        }
    }

    private static final class Session {

        private final Set<String> countedPaths = new HashSet<>();
        private long totalBytes;
    }

    private final AssetSource assets;

    public ResourceValidator(AssetSource assets) {
        if (assets == null) {
            throw new IllegalArgumentException("Asset source is required");
        }
        this.assets = assets;
    }

    public Result validate(AppResources resources) {
        if (resources == null) {
            return Result.failed(ERROR_CODE, "Resources are required", null, "");
        }
        Session session = new Session();
        Result result = validateFonts(resources, session);
        if (!result.ok()) {
            return result;
        }
        result = validateSounds(resources, session);
        if (!result.ok()) {
            return result;
        }
        result = validateWallpaper(resources.wallpaper(), session);
        if (!result.ok()) {
            return result;
        }
        result = validateIcons(resources.icons(), session);
        if (!result.ok()) {
            return result;
        }
        result = validateStrings(resources.strings());
        if (!result.ok()) {
            return result;
        }
        result = validateHaptics(resources);
        if (!result.ok()) {
            return result;
        }
        return validateMotions(resources);
    }

    private Result validateFonts(AppResources resources, Session session) {
        Map<FontRole, String> fonts = resources.fonts();
        if (fonts.size() > MAX_FONT_FILES) {
            return fail(ResourceKind.FONT, "", "At most " + MAX_FONT_FILES + " font files are allowed");
        }
        for (Map.Entry<FontRole, String> entry : fonts.entrySet()) {
            AssetResult asset = asset(entry.getValue(), ResourceKind.FONT, entry.getKey().name(),
                    MAX_FONT_BYTES, 4, session);
            if (asset.failure != null) {
                return asset.failure;
            }
            if (!isFont(asset.asset.header)) {
                return fail(ResourceKind.FONT, entry.getKey().name(), "Unsupported font format");
            }
        }
        float scale = resources.fontScale();
        if (scale != 0f) {
            if (!Float.isFinite(scale) || scale < MIN_FONT_SCALE || scale > MAX_FONT_SCALE) {
                return fail(ResourceKind.FONT, "fontScale", "Font scale must be between 0.5 and 2.0");
            }
        }
        return Result.success();
    }

    private Result validateSounds(AppResources resources, Session session) {
        Map<SoundRole, String> sounds = resources.sounds();
        if (sounds.size() > MAX_SOUND_FILES) {
            return fail(ResourceKind.SOUND, "", "At most " + MAX_SOUND_FILES + " sound files are allowed");
        }
        for (Map.Entry<SoundRole, String> entry : sounds.entrySet()) {
            AssetResult asset = asset(entry.getValue(), ResourceKind.SOUND, entry.getKey().name(),
                    MAX_SOUND_BYTES, HEADER_BYTES, session);
            if (asset.failure != null) {
                return asset.failure;
            }
            double duration = soundDuration(asset.asset.header, asset.asset.size);
            if (!(duration > 0)) {
                return fail(ResourceKind.SOUND, entry.getKey().name(), "Sound duration is unknown");
            }
            if (duration > MAX_SOUND_DURATION_SECONDS) {
                return fail(ResourceKind.SOUND, entry.getKey().name(),
                        "Sound is longer than " + MAX_SOUND_DURATION_SECONDS + " seconds");
            }
        }
        return Result.success();
    }

    private Result validateWallpaper(WallpaperSpec wallpaper, Session session) {
        if (wallpaper == null) {
            return Result.success();
        }
        if (wallpaper.kind() == WallpaperSpec.Kind.GRADIENT) {
            int count = wallpaper.colors().length;
            if (count < 2 || count > 8) {
                return fail(ResourceKind.WALLPAPER, "gradient", "Gradient requires 2 to 8 colors");
            }
            return Result.success();
        }
        if (wallpaper.kind() == WallpaperSpec.Kind.SOLID) {
            return Result.success();
        }
        AssetResult asset = asset(wallpaper.assetPath(), ResourceKind.WALLPAPER, "asset",
                MAX_WALLPAPER_BYTES, 64, session);
        if (asset.failure != null) {
            return asset.failure;
        }
        int[] dimensions = imageDimensions(asset.asset.header);
        if (dimensions == null) {
            return fail(ResourceKind.WALLPAPER, "asset", "Unsupported wallpaper format");
        }
        if (dimensions[0] <= 0 || dimensions[1] <= 0) {
            return fail(ResourceKind.WALLPAPER, "asset", "Wallpaper dimensions are unreadable");
        }
        if (dimensions[0] > MAX_WALLPAPER_EDGE || dimensions[1] > MAX_WALLPAPER_EDGE) {
            return fail(ResourceKind.WALLPAPER, "asset", "Wallpaper exceeds 4096x4096");
        }
        return Result.success();
    }

    private Result validateIcons(Map<String, String> icons, Session session) {
        if (icons.size() > MAX_ICON_FILES) {
            return fail(ResourceKind.ICON, "", "At most " + MAX_ICON_FILES + " icons are allowed");
        }
        for (Map.Entry<String, String> entry : icons.entrySet()) {
            if (!IconCatalogue.isAllowed(entry.getKey())) {
                return fail(ResourceKind.ICON, entry.getKey(), "Unknown icon key");
            }
            AssetResult asset = asset(entry.getValue(), ResourceKind.ICON, entry.getKey(),
                    MAX_ICON_BYTES, 64, session);
            if (asset.failure != null) {
                return asset.failure;
            }
            int[] dimensions = imageDimensions(asset.asset.header);
            if (dimensions == null) {
                return fail(ResourceKind.ICON, entry.getKey(), "Unsupported icon format");
            }
            if (dimensions[0] != ICON_EDGE || dimensions[1] != ICON_EDGE) {
                return fail(ResourceKind.ICON, entry.getKey(), "Icons must be 512x512");
            }
        }
        return Result.success();
    }

    private Result validateStrings(Map<String, String> strings) {
        if (strings.size() > MAX_STRING_ENTRIES) {
            return fail(ResourceKind.STRINGS, "", "At most " + MAX_STRING_ENTRIES + " strings are allowed");
        }
        for (Map.Entry<String, String> entry : strings.entrySet()) {
            if (!StringAllowlist.isAllowed(entry.getKey())) {
                return fail(ResourceKind.STRINGS, entry.getKey(), "String key is not allowed");
            }
            String value = entry.getValue();
            if (value == null || value.length() > MAX_STRING_LENGTH) {
                return fail(ResourceKind.STRINGS, entry.getKey(), "String value exceeds 2000 characters");
            }
            if (value.indexOf('<') >= 0 || value.indexOf('>') >= 0) {
                return fail(ResourceKind.STRINGS, entry.getKey(), "String values must be plain text");
            }
        }
        return Result.success();
    }

    private Result validateHaptics(AppResources resources) {
        Map<HapticRole, int[]> haptics = resources.haptics();
        if (haptics.size() > MAX_HAPTIC_ENTRIES) {
            return fail(ResourceKind.HAPTICS, "", "At most " + MAX_HAPTIC_ENTRIES + " haptic roles are allowed");
        }
        for (Map.Entry<HapticRole, int[]> entry : haptics.entrySet()) {
            int[] pattern = entry.getValue();
            if (pattern.length < 1 || pattern.length > MAX_HAPTIC_STEPS) {
                return fail(ResourceKind.HAPTICS, entry.getKey().name(), "Haptic pattern needs 1 to 8 steps");
            }
            long total = 0;
            for (int step : pattern) {
                if (step < 0) {
                    return fail(ResourceKind.HAPTICS, entry.getKey().name(), "Haptic steps must be non-negative");
                }
                total += step;
            }
            if (total > MAX_HAPTIC_DURATION_MS) {
                return fail(ResourceKind.HAPTICS, entry.getKey().name(), "Haptic pattern exceeds 2000 ms");
            }
        }
        return Result.success();
    }

    private Result validateMotions(AppResources resources) {
        if (resources.motions().size() > MAX_MOTION_ENTRIES) {
            return fail(ResourceKind.MOTION, "", "At most " + MAX_MOTION_ENTRIES + " motions are allowed");
        }
        for (Map.Entry<MotionRole, AppResources.Motion> entry : resources.motions().entrySet()) {
            AppResources.Motion motion = entry.getValue();
            if (motion.durationMs() < 0 || motion.durationMs() > MAX_MOTION_DURATION_MS) {
                return fail(ResourceKind.MOTION, entry.getKey().name(), "Motion duration must be 0 to 5000 ms");
            }
            if (!Float.isFinite(motion.easing())) {
                return fail(ResourceKind.MOTION, entry.getKey().name(), "Motion easing must be finite");
            }
        }
        return Result.success();
    }

    private AssetResult asset(
            String path,
            ResourceKind kind,
            String role,
            long maxBytes,
            int previewBytes,
            Session session
    ) {
        if (path == null || path.isBlank()) {
            return AssetResult.failure(fail(kind, role, "Asset path is required"));
        }
        long size;
        try {
            size = assets.size(path);
        } catch (IOException | RuntimeException error) {
            return AssetResult.failure(fail(kind, role, "Asset is not readable"));
        }
        if (size <= 0) {
            return AssetResult.failure(fail(kind, role, "Asset is not readable"));
        }
        if (size > maxBytes) {
            return AssetResult.failure(fail(kind, role, "Asset exceeds " + maxBytes + " bytes"));
        }
        if (session.countedPaths.add(path)) {
            session.totalBytes += size;
            if (session.totalBytes > MAX_TOTAL_ASSET_BYTES) {
                return AssetResult.failure(fail(kind, role, "Copied assets exceed 32 MB"));
            }
        }
        int preview = kind == ResourceKind.SOUND
                ? (int) Math.min(size, MAX_SOUND_BYTES)
                : previewBytes;
        byte[] header;
        try {
            header = assets.read(path, preview);
        } catch (IOException | RuntimeException error) {
            return AssetResult.failure(fail(kind, role, "Asset is not readable"));
        }
        if (header == null || header.length == 0) {
            return AssetResult.failure(fail(kind, role, "Asset is empty"));
        }
        return AssetResult.success(new Asset(path, size, header));
    }

    private static Result fail(ResourceKind kind, String role, String message) {
        String label = role == null || role.isEmpty() ? kind.name() : kind.name() + " " + role;
        return Result.failed(ERROR_CODE, label + ": " + message, kind, role);
    }

    private static boolean isFont(byte[] header) {
        if (header.length < 4) {
            return false;
        }
        if (header[0] == 0 && header[1] == 1 && header[2] == 0 && header[3] == 0) {
            return true;
        }
        String tag = ascii(header, 0, 4);
        return "OTTO".equals(tag) || "true".equals(tag) || "ttcf".equals(tag);
    }

    private static double soundDuration(byte[] header, long fileSize) {
        if (isWav(header)) {
            return wavDuration(header);
        }
        if (isOgg(header)) {
            return oggDuration(header);
        }
        if (isMp3(header)) {
            return mp3Duration(header, fileSize);
        }
        return -1;
    }

    private static boolean isWav(byte[] header) {
        return header.length >= 12 && "RIFF".equals(ascii(header, 0, 4)) && "WAVE".equals(ascii(header, 8, 4));
    }

    private static boolean isOgg(byte[] header) {
        return header.length >= 4 && "OggS".equals(ascii(header, 0, 4));
    }

    private static double oggDuration(byte[] data) {
        if (data.length < 28 || !"OggS".equals(ascii(data, 0, 4))) {
            return -1;
        }
        int segments = data[26] & 0xff;
        int payload = 27 + segments;
        if (payload + 16 > data.length) {
            return -1;
        }
        int sampleRate;
        if (data[payload] == 0x01 && "vorbis".equals(ascii(data, payload + 1, 6))) {
            sampleRate = (int) le32(data, payload + 12);
        } else if (data[payload] == 'O' && "OpusHead".equals(ascii(data, payload, 8))) {
            sampleRate = 48000;
        } else {
            return -1;
        }
        if (sampleRate <= 0) {
            return -1;
        }
        for (int offset = data.length - 27; offset >= 0; offset--) {
            if (data[offset] != 'O' || !"OggS".equals(ascii(data, offset, 4))) {
                continue;
            }
            long granule = le64(data, offset + 6);
            if (granule > 0) {
                return granule / (double) sampleRate;
            }
        }
        return -1;
    }

    private static long le64(byte[] data, int offset) {
        if (offset + 8 > data.length) {
            return -1;
        }
        long value = 0;
        for (int index = 7; index >= 0; index--) {
            value = (value << 8) | (data[offset + index] & 0xffL);
        }
        return value;
    }

    private static boolean isMp3(byte[] header) {
        if (header.length >= 3 && "ID3".equals(ascii(header, 0, 3))) {
            return true;
        }
        return header.length >= 2 && (header[0] & 0xff) == 0xff && (header[1] & 0xe0) == 0xe0;
    }

    private static double wavDuration(byte[] header) {
        int offset = 12;
        int byteRate = 0;
        long dataSize = -1;
        while (offset + 8 <= header.length) {
            String id = ascii(header, offset, 4);
            long chunkSize = le32(header, offset + 4);
            int payload = offset + 8;
            if ("fmt ".equals(id)) {
                if (payload + 16 > header.length) {
                    return -1;
                }
                byteRate = (int) le32(header, payload + 8);
            } else if ("data".equals(id)) {
                dataSize = chunkSize;
                break;
            }
            long next = payload + chunkSize + (chunkSize & 1);
            if (next <= offset) {
                return -1;
            }
            offset = (int) next;
        }
        if (byteRate <= 0 || dataSize <= 0) {
            return -1;
        }
        return dataSize / (double) byteRate;
    }

    private static double mp3Duration(byte[] header, long fileSize) {
        int offset = 0;
        if (header.length >= 10 && "ID3".equals(ascii(header, 0, 3))) {
            long tagSize = ((long) (header[6] & 0x7f) << 21)
                    | ((long) (header[7] & 0x7f) << 14)
                    | ((long) (header[8] & 0x7f) << 7)
                    | (header[9] & 0x7f);
            offset = (int) (10 + tagSize);
            if ((header[5] & 0x10) != 0) {
                offset += 10;
            }
        }
        while (offset + 4 <= header.length) {
            if ((header[offset] & 0xff) == 0xff && (header[offset + 1] & 0xe0) == 0xe0) {
                break;
            }
            offset++;
        }
        if (offset + 4 > header.length) {
            return -1;
        }
        int first = header[offset] & 0xff;
        int second = header[offset + 1] & 0xff;
        int third = header[offset + 2] & 0xff;
        if (first != 0xff || (second & 0xe0) != 0xe0) {
            return -1;
        }
        int versionBits = (second >> 3) & 0x03;
        int layerBits = (second >> 1) & 0x03;
        if (versionBits == 1 || layerBits != 1) {
            return -1;
        }
        int bitrateIndex = (third >> 4) & 0x0f;
        int sampleRateIndex = (third >> 2) & 0x03;
        int padding = (third >> 1) & 0x01;
        if (bitrateIndex == 0 || bitrateIndex == 15 || sampleRateIndex == 3) {
            return -1;
        }
        boolean mpeg1 = versionBits == 3;
        int bitrate = (mpeg1 ? MPEG1_LAYER3_BITRATES : MPEG2_LAYER3_BITRATES)[bitrateIndex] * 1000;
        int sampleRate = sampleRate(versionBits, sampleRateIndex);
        if (bitrate <= 0 || sampleRate <= 0) {
            return -1;
        }
        int frameLength = (mpeg1 ? 144 : 72) * bitrate / sampleRate + padding;
        if (frameLength <= 0) {
            return -1;
        }
        long audioBytes = fileSize - offset;
        if (audioBytes <= 0) {
            return -1;
        }
        long frameCount = audioBytes / frameLength;
        long samplesPerFrame = mpeg1 ? 1152 : 576;
        return frameCount * samplesPerFrame / (double) sampleRate;
    }

    private static int sampleRate(int versionBits, int index) {
        if (versionBits == 3) {
            return MPEG1_SAMPLE_RATES[index];
        }
        if (versionBits == 2) {
            return MPEG2_SAMPLE_RATES[index];
        }
        return MPEG25_SAMPLE_RATES[index];
    }

    private static int[] imageDimensions(byte[] header) {
        if (isPng(header)) {
            if (header.length < 24 || !"IHDR".equals(ascii(header, 12, 4))) {
                return null;
            }
            int width = (int) be32(header, 16);
            int height = (int) be32(header, 20);
            return new int[]{width, height};
        }
        if (isWebp(header)) {
            return webpDimensions(header);
        }
        return null;
    }

    private static boolean isPng(byte[] header) {
        if (header.length < 8) {
            return false;
        }
        int[] magic = {0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
        for (int index = 0; index < magic.length; index++) {
            if ((header[index] & 0xff) != magic[index]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isWebp(byte[] header) {
        return header.length >= 16
                && "RIFF".equals(ascii(header, 0, 4))
                && "WEBP".equals(ascii(header, 8, 4));
    }

    private static int[] webpDimensions(byte[] header) {
        String chunk = ascii(header, 12, 4);
        int payload = 20;
        if ("VP8 ".equals(chunk)) {
            if (header.length < payload + 10
                    || (header[payload + 3] & 0xff) != 0x9d
                    || (header[payload + 4] & 0xff) != 0x01
                    || (header[payload + 5] & 0xff) != 0x2a) {
                return null;
            }
            int width = le16(header, payload + 6) & 0x3fff;
            int height = le16(header, payload + 8) & 0x3fff;
            return new int[]{width, height};
        }
        if ("VP8L".equals(chunk)) {
            if (header.length < payload + 5 || (header[payload] & 0xff) != 0x2f) {
                return null;
            }
            long bits = le32(header, payload + 1);
            int width = 1 + (int) (bits & 0x3fff);
            int height = 1 + (int) ((bits >> 14) & 0x3fff);
            return new int[]{width, height};
        }
        if ("VP8X".equals(chunk)) {
            if (header.length < payload + 10) {
                return null;
            }
            int width = 1 + ((header[payload + 4] & 0xff)
                    | ((header[payload + 5] & 0xff) << 8)
                    | ((header[payload + 6] & 0xff) << 16));
            int height = 1 + ((header[payload + 7] & 0xff)
                    | ((header[payload + 8] & 0xff) << 8)
                    | ((header[payload + 9] & 0xff) << 16));
            return new int[]{width, height};
        }
        return null;
    }

    private static int le16(byte[] source, int offset) {
        return (source[offset] & 0xff) | ((source[offset + 1] & 0xff) << 8);
    }

    private static long le32(byte[] source, int offset) {
        return (source[offset] & 0xffL)
                | ((source[offset + 1] & 0xffL) << 8)
                | ((source[offset + 2] & 0xffL) << 16)
                | ((source[offset + 3] & 0xffL) << 24);
    }

    private static long be32(byte[] source, int offset) {
        return ((source[offset] & 0xffL) << 24)
                | ((source[offset + 1] & 0xffL) << 16)
                | ((source[offset + 2] & 0xffL) << 8)
                | (source[offset + 3] & 0xffL);
    }

    private static String ascii(byte[] source, int offset, int length) {
        if (offset < 0 || length < 0 || offset + length > source.length) {
            return "";
        }
        StringBuilder builder = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            builder.append((char) (source[offset + index] & 0xff));
        }
        return builder.toString();
    }
}
