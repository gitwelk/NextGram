package dev.nextgram.updates;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicBoolean;

public final class NextGramUpdates {

    public enum CheckStatus {
        UPDATE_AVAILABLE,
        UP_TO_DATE,
        NO_RELEASES,
        ERROR
    }

    public interface CheckCallback {
        void onResult(CheckStatus status, NextGramUpdateInfo info, NextGramUpdateChecker.CheckException error);
    }

    public interface DownloadListener {
        void onProgress(long downloaded, long total);

        void onCompleted(File file);

        void onCancelled();

        void onError(NextGramUpdateChecker.CheckException error);
    }

    private static final String PREFS = "nextgram_app_updates";
    private static final String KEY_AUTO_CHECK = "auto_check";
    private static final String KEY_AUTO_DOWNLOAD = "auto_download";
    private static final String KEY_LAST_CHECK = "last_check";
    private static final String KEY_CACHED_TAG = "cached_tag";
    private static final String KEY_CACHED_VERSION = "cached_version";
    private static final String KEY_CACHED_TITLE = "cached_title";
    private static final String KEY_CACHED_CHANGELOG = "cached_changelog";
    private static final String KEY_CACHED_PUBLISHED = "cached_published";
    private static final String KEY_CACHED_ASSET = "cached_asset";
    private static final String KEY_CACHED_URL = "cached_url";
    private static final String KEY_CACHED_SIZE = "cached_size";
    private static final long CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;

    private static NextGramUpdates instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private NextGramUpdateInfo availableUpdate;
    private boolean checking;
    private boolean downloading;
    private long downloadBytes;
    private long downloadTotal;
    private AtomicBoolean activeCancel;
    private WeakReference<DownloadListener> activeListener;
    private String shownTagInSession;

    private NextGramUpdates(Context context) {
        appContext = context.getApplicationContext();
        prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        availableUpdate = loadCachedUpdate();
        if (availableUpdate != null && !NextGramUpdateChecker.isNewerVersion(availableUpdate.version(), currentVersion())) {
            clearCachedUpdate();
            cleanUpdatesDir(null);
            availableUpdate = null;
        }
    }

    public static synchronized NextGramUpdates get(Context context) {
        if (instance == null) {
            instance = new NextGramUpdates(context);
        }
        return instance;
    }

    public boolean isAutoCheckEnabled() {
        return prefs.getBoolean(KEY_AUTO_CHECK, false);
    }

    public void setAutoCheckEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK, enabled).apply();
    }

    public boolean isAutoDownloadEnabled() {
        return prefs.getBoolean(KEY_AUTO_DOWNLOAD, false);
    }

    public void setAutoDownloadEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_DOWNLOAD, enabled).apply();
    }

    public long lastCheckTime() {
        return prefs.getLong(KEY_LAST_CHECK, 0L);
    }

    public boolean isCheckDue() {
        return System.currentTimeMillis() - lastCheckTime() >= CHECK_INTERVAL_MS;
    }

    public boolean isChecking() {
        return checking;
    }

    public boolean isDownloading() {
        return downloading;
    }

    public long downloadBytes() {
        return downloadBytes;
    }

    public long downloadTotal() {
        return downloadTotal;
    }

    public NextGramUpdateInfo availableUpdate() {
        return availableUpdate;
    }

    public void setDownloadListener(DownloadListener listener) {
        activeListener = listener != null ? new WeakReference<>(listener) : null;
    }

    public String currentVersion() {
        if (BuildVars.BUILD_VERSION_STRING != null && !BuildVars.BUILD_VERSION_STRING.isEmpty()) {
            return BuildVars.BUILD_VERSION_STRING;
        }
        try {
            PackageInfo info = appContext.getPackageManager()
                    .getPackageInfo(appContext.getPackageName(), 0);
            if (info.versionName != null && !info.versionName.isEmpty()) {
                return info.versionName;
            }
        } catch (Exception ignored) {
        }
        return "0.0.0";
    }

    public void maybeAutoCheck(Activity activity) {
        if (!isAutoCheckEnabled() || !isCheckDue() || checking) {
            return;
        }
        check(false, (status, info, error) -> {
            if (status != CheckStatus.UPDATE_AVAILABLE || info == null) {
                return;
            }
            if (isAutoDownloadEnabled() && info.hasApk() && downloadedApk(info) == null) {
                startDownload(info, new DownloadListener() {
                    @Override
                    public void onProgress(long downloaded, long total) {
                    }

                    @Override
                    public void onCompleted(File file) {
                        promptUpdateIfForeground(info);
                    }

                    @Override
                    public void onCancelled() {
                    }

                    @Override
                    public void onError(NextGramUpdateChecker.CheckException downloadError) {
                    }
                });
                return;
            }
            promptUpdateIfForeground(info);
        });
    }

    private void promptUpdateIfForeground(NextGramUpdateInfo info) {
        if (info.tagName().equals(shownTagInSession)) {
            return;
        }
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        shownTagInSession = info.tagName();
        NextGramUpdateDialog.show(activity, info, null);
    }

    public void check(boolean manual, CheckCallback callback) {
        if (checking) {
            return;
        }
        checking = true;
        new Thread(() -> {
            try {
                NextGramUpdateInfo latest = NextGramUpdateChecker.fetchLatestRelease(Build.SUPPORTED_ABIS);
                mainHandler.post(() -> {
                    checking = false;
                    prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();
                    if (latest == null) {
                        availableUpdate = null;
                        clearCachedUpdate();
                        if (callback != null) {
                            callback.onResult(CheckStatus.NO_RELEASES, null, null);
                        }
                        return;
                    }
                    if (NextGramUpdateChecker.isNewerVersion(latest.version(), currentVersion())) {
                        availableUpdate = latest;
                        saveCachedUpdate(latest);
                        if (callback != null) {
                            callback.onResult(CheckStatus.UPDATE_AVAILABLE, latest, null);
                        }
                    } else {
                        availableUpdate = null;
                        clearCachedUpdate();
                        cleanUpdatesDir(null);
                        if (callback != null) {
                            callback.onResult(CheckStatus.UP_TO_DATE, latest, null);
                        }
                    }
                });
            } catch (NextGramUpdateChecker.CheckException e) {
                mainHandler.post(() -> {
                    checking = false;
                    if (callback != null) {
                        callback.onResult(CheckStatus.ERROR, null, e);
                    }
                });
            }
        }, "nextgram-update-check").start();
    }

    public void startDownload(NextGramUpdateInfo info, DownloadListener listener) {
        if (info == null || !info.hasApk()) {
            if (listener != null) {
                listener.onError(new NextGramUpdateChecker.CheckException(
                        0, LocaleController.getString(R.string.NextGramUpdatesNoApk)));
            }
            return;
        }
        if (downloading) {
            if (listener != null) {
                setDownloadListener(listener);
                listener.onProgress(downloadBytes, downloadTotal);
            }
            return;
        }
        File target = apkFile(info);
        cleanUpdatesDir(target.getName());
        AtomicBoolean cancelled = new AtomicBoolean(false);
        activeCancel = cancelled;
        activeListener = listener != null ? new WeakReference<>(listener) : null;
        downloading = true;
        downloadBytes = 0L;
        downloadTotal = info.sizeBytes();

        new Thread(() -> {
            try {
                File result = NextGramUpdateChecker.downloadApk(
                        info.downloadUrl(),
                        target,
                        info.sizeBytes(),
                        cancelled,
                        (downloaded, total) -> mainHandler.post(() -> {
                            if (activeCancel != cancelled) {
                                return;
                            }
                            downloadBytes = downloaded;
                            downloadTotal = total;
                            DownloadListener current = currentListener();
                            if (current != null) {
                                current.onProgress(downloaded, total);
                            }
                        })
                );
                mainHandler.post(() -> {
                    if (activeCancel != cancelled) {
                        return;
                    }
                    downloading = false;
                    activeCancel = null;
                    DownloadListener current = currentListener();
                    if (current != null) {
                        current.onCompleted(result);
                    }
                });
            } catch (NextGramUpdateChecker.CancelledException e) {
                mainHandler.post(() -> {
                    if (activeCancel != cancelled) {
                        return;
                    }
                    downloading = false;
                    activeCancel = null;
                    downloadBytes = 0L;
                    downloadTotal = 0L;
                    DownloadListener current = currentListener();
                    if (current != null) {
                        current.onCancelled();
                    }
                });
            } catch (NextGramUpdateChecker.CheckException e) {
                mainHandler.post(() -> {
                    if (activeCancel != cancelled) {
                        return;
                    }
                    downloading = false;
                    activeCancel = null;
                    DownloadListener current = currentListener();
                    if (current != null) {
                        current.onError(e);
                    }
                });
            }
        }, "nextgram-update-download").start();
    }

    public void cancelDownload() {
        AtomicBoolean cancel = activeCancel;
        if (cancel != null) {
            cancel.set(true);
        }
    }

    public File downloadedApk(NextGramUpdateInfo info) {
        if (info == null || !info.hasApk() || downloading) {
            return null;
        }
        File file = apkFile(info);
        if (!file.exists() || !file.isFile() || file.length() <= 0L) {
            return null;
        }
        if (info.sizeBytes() > 0L && file.length() != info.sizeBytes()) {
            return null;
        }
        return file;
    }

    public boolean installApk(Activity activity, File file, Theme.ResourcesProvider resourcesProvider) {
        if (activity == null || file == null || !file.exists()) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !appContext.getPackageManager().canRequestPackageInstalls()) {
            AlertsCreator.createApkRestrictedDialog(activity, resourcesProvider).show();
            return false;
        }
        try {
            Uri uri = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    ? FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", file)
                    : Uri.fromFile(file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
            return true;
        } catch (Exception e) {
            Toast.makeText(activity, LocaleController.getString(R.string.NextGramUpdatesInstallError), Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    private DownloadListener currentListener() {
        return activeListener != null ? activeListener.get() : null;
    }

    private File updatesDir() {
        return new File(appContext.getFilesDir(), "cache/updates");
    }

    private File apkFile(NextGramUpdateInfo info) {
        String fileName = NextGramUpdateChecker.sanitizeFileName(
                info.version() + "-" + info.assetName());
        return new File(updatesDir(), fileName);
    }

    private void cleanUpdatesDir(String keepName) {
        File dir = updatesDir();
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (keepName == null || !file.getName().equals(keepName)) {
                file.delete();
            }
        }
    }

    private void saveCachedUpdate(NextGramUpdateInfo info) {
        prefs.edit()
                .putString(KEY_CACHED_TAG, info.tagName())
                .putString(KEY_CACHED_VERSION, info.version())
                .putString(KEY_CACHED_TITLE, info.title())
                .putString(KEY_CACHED_CHANGELOG, info.changelog())
                .putString(KEY_CACHED_PUBLISHED, info.publishedAt())
                .putString(KEY_CACHED_ASSET, info.assetName())
                .putString(KEY_CACHED_URL, info.downloadUrl())
                .putLong(KEY_CACHED_SIZE, info.sizeBytes())
                .apply();
    }

    private void clearCachedUpdate() {
        prefs.edit()
                .remove(KEY_CACHED_TAG)
                .remove(KEY_CACHED_VERSION)
                .remove(KEY_CACHED_TITLE)
                .remove(KEY_CACHED_CHANGELOG)
                .remove(KEY_CACHED_PUBLISHED)
                .remove(KEY_CACHED_ASSET)
                .remove(KEY_CACHED_URL)
                .remove(KEY_CACHED_SIZE)
                .apply();
    }

    private NextGramUpdateInfo loadCachedUpdate() {
        String version = prefs.getString(KEY_CACHED_VERSION, "");
        if (version == null || version.isEmpty()) {
            return null;
        }
        return new NextGramUpdateInfo(
                prefs.getString(KEY_CACHED_TAG, ""),
                version,
                prefs.getString(KEY_CACHED_TITLE, ""),
                prefs.getString(KEY_CACHED_CHANGELOG, ""),
                prefs.getString(KEY_CACHED_PUBLISHED, ""),
                prefs.getString(KEY_CACHED_ASSET, ""),
                prefs.getString(KEY_CACHED_URL, ""),
                prefs.getLong(KEY_CACHED_SIZE, 0L)
        );
    }
}
