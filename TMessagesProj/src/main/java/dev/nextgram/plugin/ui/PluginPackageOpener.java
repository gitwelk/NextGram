package dev.nextgram.plugin.ui;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

public final class PluginPackageOpener {

    public static final String MIME = "application/vnd.nextgram.plugin+zip";
    public static final String MIME_ALIAS = "application/x-nextgram-plugin";

    private static final long MAX_PACKAGE_SIZE = 64L * 1024 * 1024;

    private PluginPackageOpener() {
    }

    public static boolean isNgpName(String name) {
        return name != null && name.toLowerCase(Locale.US).endsWith(".ngp");
    }

    public static boolean matches(Intent intent) {
        if (intent == null) {
            return false;
        }
        if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            Uri uri = intent.getData();
            return uri != null && (isPluginMime(intent.getType()) || isNgpName(uri.getLastPathSegment()));
        }
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            Uri uri = streamUri(intent);
            return uri != null && (isPluginMime(intent.getType())
                    || isPluginMime(clipMimeType(intent))
                    || isNgpName(uri.getLastPathSegment()));
        }
        return false;
    }

    public static boolean open(LaunchActivity activity, File file) {
        if (activity == null || file == null || !file.exists() || !isNgpName(file.getName())) {
            return false;
        }
        showSheet(activity, file);
        return true;
    }

    private static void showSheet(LaunchActivity activity, File file) {
        BaseFragment host = LaunchActivity.getSafeLastFragment();
        PluginInstallSheet.show(activity, host != null ? host.getResourceProvider() : null, file);
    }

    public static boolean handle(LaunchActivity activity, Intent intent) {
        if (activity == null || intent == null) {
            return false;
        }
        Uri uri;
        if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            uri = intent.getData();
            if (uri == null || !isPluginPackage(activity, uri, intent.getType())) {
                return false;
            }
        } else if (Intent.ACTION_SEND.equals(intent.getAction())) {
            uri = streamUri(intent);
            String type = isPluginMime(intent.getType()) ? intent.getType() : clipMimeType(intent);
            if (uri == null || !isPluginPackage(activity, uri, type)) {
                return false;
            }
        } else {
            return false;
        }
        return openUri(activity, uri);
    }

    private static boolean isPluginPackage(LaunchActivity activity, Uri uri, String declaredMime) {
        if (isPluginMime(declaredMime)) {
            return true;
        }
        if (isNgpName(uri.getLastPathSegment())) {
            return true;
        }
        ContentResolver resolver = activity.getContentResolver();
        if (isPluginMime(resolver.getType(uri))) {
            return true;
        }
        return isNgpName(displayName(resolver, uri));
    }

    private static boolean openUri(LaunchActivity activity, Uri uri) {
        if ("file".equals(uri.getScheme())) {
            String path = uri.getPath();
            if (path == null) {
                return false;
            }
            File file = new File(path);
            if (isNgpName(file.getName())) {
                return open(activity, file);
            }
        }
        copyAndOpen(activity, uri);
        return true;
    }

    private static Uri streamUri(Intent intent) {
        Uri stream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (stream != null) {
            return stream;
        }
        ClipData clip = intent.getClipData();
        if (clip != null && clip.getItemCount() > 0) {
            return clip.getItemAt(0).getUri();
        }
        return null;
    }

    private static String clipMimeType(Intent intent) {
        ClipData clip = intent.getClipData();
        if (clip == null || clip.getDescription().getMimeTypeCount() == 0) {
            return null;
        }
        return clip.getDescription().getMimeType(0);
    }

    private static boolean isPluginMime(String type) {
        return MIME.equals(type) || MIME_ALIAS.equals(type);
    }

    private static void copyAndOpen(LaunchActivity activity, Uri uri) {
        ContentResolver resolver = activity.getContentResolver();
        String name = displayName(resolver, uri);
        File target = new File(activity.getCacheDir(),
                "nextgram-open-" + System.currentTimeMillis() + ".ngp");
        new Thread(() -> {
            Exception failure = null;
            try (InputStream input = resolver.openInputStream(uri);
                 FileOutputStream output = new FileOutputStream(target)) {
                if (input == null) {
                    throw new java.io.IOException("Cannot open the selected file");
                }
                byte[] buffer = new byte[8192];
                long total = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_PACKAGE_SIZE) {
                        throw new java.io.IOException("Package is larger than 64 MB");
                    }
                    output.write(buffer, 0, read);
                }
            } catch (Exception error) {
                failure = error;
            }
            final Exception result = failure;
            AndroidUtilities.runOnUIThread(() -> {
                if (result != null) {
                    FileLog.e(result);
                    if (target.exists()) {
                        target.delete();
                    }
                    return;
                }
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    showSheet(activity, target);
                }
            });
        }, "ngp-open-" + (name != null ? name : "package")).start();
    }

    private static String displayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String value = cursor.getString(index);
                    if (!TextUtils.isEmpty(value)) {
                        return value;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
