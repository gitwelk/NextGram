package org.telegram.messenger;

import org.telegram.tgnet.ConnectionsManager;

import java.util.IdentityHashMap;
import java.util.Map;

public final class TransferSpeedPolicy {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 4;

    private static final int[] DOWNLOAD_CHUNK_SIZE_BIG = {
            1024 * 128,
            1024 * 256,
            1024 * 512,
            1024 * 512,
            1024 * 512
    };
    private static final int[] DOWNLOAD_MAX_REQUESTS = {4, 6, 8, 12, 16};
    private static final int[] DOWNLOAD_CONNECTIONS = {2, 4, 4, 8, 8};
    private static final int[] DOWNLOAD_BYTE_BUDGET_MB = {2, 4, 8, 12, 16};
    private static final int[] DOWNLOAD_LARGE_QUEUE_MAX = {2, 2, 3, 4, 4};
    private static final int[] DOWNLOAD_SMALL_QUEUE_MAX = {5, 7, 9, 11, 13};

    private static final int[] UPLOAD_CONNECTIONS = {4, 4, 8, 8, 8};
    private static final int[] UPLOAD_MAX_KBYTES = {
            1024 * 8,
            1024 * 10,
            1024 * 12,
            1024 * 16,
            1024 * 24
    };
    private static final int[] UPLOAD_MAX_CONCURRENT = {1, 1, 2, 2, 3};

    private static final Map<Object, State> OWNERS = new IdentityHashMap<>();
    private static volatile int effectiveDownloadLevel;
    private static volatile int effectiveUploadLevel;

    private TransferSpeedPolicy() {
    }

    public static int clampLevel(int level) {
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }

    public static synchronized void setDownload(Object owner, int level) {
        if (owner == null) {
            return;
        }
        int safe = level <= 0 ? 0 : clampLevel(level);
        State state = OWNERS.get(owner);
        if (state == null) {
            if (safe == 0) {
                return;
            }
            state = new State();
            OWNERS.put(owner, state);
        }
        state.downloadLevel = safe;
        if (state.downloadLevel == 0 && state.uploadLevel == 0) {
            OWNERS.remove(owner);
        }
        recompute();
    }

    public static synchronized void setUpload(Object owner, int level) {
        if (owner == null) {
            return;
        }
        int safe = level <= 0 ? 0 : clampLevel(level);
        State state = OWNERS.get(owner);
        if (state == null) {
            if (safe == 0) {
                return;
            }
            state = new State();
            OWNERS.put(owner, state);
        }
        state.uploadLevel = safe;
        if (state.downloadLevel == 0 && state.uploadLevel == 0) {
            OWNERS.remove(owner);
        }
        recompute();
    }

    public static synchronized void clear(Object owner) {
        if (owner != null && OWNERS.remove(owner) != null) {
            recompute();
        }
    }

    private static void recompute() {
        int maxDownload = 0;
        int maxUpload = 0;
        for (State state : OWNERS.values()) {
            maxDownload = Math.max(maxDownload, state.downloadLevel);
            maxUpload = Math.max(maxUpload, state.uploadLevel);
        }
        effectiveDownloadLevel = maxDownload;
        effectiveUploadLevel = maxUpload;
    }

    public static int downloadLevel() {
        return effectiveDownloadLevel;
    }

    public static int uploadLevel() {
        return effectiveUploadLevel;
    }

    public static int downloadChunkSizeBig(int stock) {
        int level = effectiveDownloadLevel;
        return level <= 0 ? stock : Math.max(stock, DOWNLOAD_CHUNK_SIZE_BIG[level]);
    }

    public static int downloadMaxRequests(int stock) {
        int level = effectiveDownloadLevel;
        return level <= 0 ? stock : Math.max(stock, DOWNLOAD_MAX_REQUESTS[level]);
    }

    public static int downloadConnectionsCount(int stock) {
        int level = effectiveDownloadLevel;
        if (level <= 0) {
            return stock;
        }
        return Math.min(ConnectionsManager.DownloadConnectionsCount,
                Math.max(stock, DOWNLOAD_CONNECTIONS[level]));
    }

    public static int downloadByteBudget(int stock) {
        int level = effectiveDownloadLevel;
        return level <= 0 ? stock : Math.max(stock, DOWNLOAD_BYTE_BUDGET_MB[level] * 1024 * 1024);
    }

    public static int maxActiveDownloadOperations(boolean large, int stock) {
        int level = effectiveDownloadLevel;
        if (level <= 0) {
            return stock;
        }
        return Math.max(stock, large ? DOWNLOAD_LARGE_QUEUE_MAX[level] : DOWNLOAD_SMALL_QUEUE_MAX[level]);
    }

    public static int uploadConnectionsCount(int stock) {
        int level = effectiveUploadLevel;
        if (level <= 0) {
            return stock;
        }
        return Math.min(ConnectionsManager.UploadConnectionsCountPremium,
                Math.max(stock, UPLOAD_CONNECTIONS[level]));
    }

    public static int uploadMaxKBytes(int stock) {
        int level = effectiveUploadLevel;
        return level <= 0 ? stock : Math.max(stock, UPLOAD_MAX_KBYTES[level]);
    }

    public static int maxConcurrentUploads(int stock) {
        int level = effectiveUploadLevel;
        return level <= 0 ? stock : Math.max(stock, UPLOAD_MAX_CONCURRENT[level]);
    }

    private static final class State {
        int downloadLevel;
        int uploadLevel;
    }
}
