package dev.nextgram.plugin.ui;

import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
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
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction()) || intent.getData() == null) {
            return false;
        }
        String type = intent.getType();
        if (MIME.equals(type) || MIME_ALIAS.equals(type)) {
            return true;
        }
        Uri uri = intent.getData();
        return isNgpName(uri.getLastPathSegment());
    }

    public static boolean open(LaunchActivity activity, File file) {
        if (activity == null || file == null || !file.exists() || !isNgpName(file.getName())) {
            return false;
        }
        activity.presentFragment(new NextGramPluginInstallActivity(file));
        return true;
    }

    public static boolean handle(LaunchActivity activity, Intent intent) {
        if (activity == null || intent == null || !matches(intent)) {
            return false;
        }
        Uri uri = intent.getData();
        if (uri == null) {
            return false;
        }
        if ("file".equals(uri.getScheme())) {
            String path = uri.getPath();
            return path != null && open(activity, new File(path));
        }
        copyAndOpen(activity, uri);
        return true;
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
                    activity.presentFragment(new NextGramPluginInstallActivity(target));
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
