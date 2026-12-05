package dev.nextgram.plugin.v1.capabilities;

public final class LocationSnapshot {

    private final double latitude;
    private final double longitude;
    private final float accuracyMeters;
    private final long time;
    private final String provider;

    public LocationSnapshot(
            double latitude,
            double longitude,
            float accuracyMeters,
            long time,
            String provider
    ) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.accuracyMeters = accuracyMeters;
        this.time = time;
        this.provider = provider != null ? provider : "";
    }

    public double latitude() {
        return latitude;
    }

    public double longitude() {
        return longitude;
    }

    public float accuracyMeters() {
        return accuracyMeters;
    }

    public long time() {
        return time;
    }

    public String provider() {
        return provider;
    }
}
