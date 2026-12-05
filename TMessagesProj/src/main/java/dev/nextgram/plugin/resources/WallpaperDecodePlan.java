package dev.nextgram.plugin.resources;

public final class WallpaperDecodePlan {

    public static final int MAX_EDGE = 4096;

    private WallpaperDecodePlan() {
    }

    public static boolean isUsable(int width, int height) {
        return width > 0 && height > 0;
    }

    public static int sampleSize(int width, int height, int maxEdge) {
        int sample = 1;
        while (width / sample > maxEdge || height / sample > maxEdge) {
            sample *= 2;
        }
        return sample;
    }
}
