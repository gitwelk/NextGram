package dev.nextgram.plugin.host;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import org.telegram.messenger.browser.Browser;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public final class PluginLinkLauncher {

    private static final int MAX_URL_LENGTH = 2_048;

    private PluginLinkLauncher() {
    }

    public static String validate(String url) {
        if (url == null || url.isEmpty() || url.length() > MAX_URL_LENGTH) {
            return "link is empty or too long";
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException error) {
            return "link is malformed";
        }
        if (uri.getScheme() == null || uri.getUserInfo() != null) {
            return "link is malformed";
        }
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        if ("tg".equals(scheme)) {
            if (uri.getRawSchemeSpecificPart() == null || uri.getRawSchemeSpecificPart().isEmpty()) {
                return "link is malformed";
            }
            return null;
        }
        if ("https".equals(scheme)) {
            String host = uri.getHost();
            if (host == null || uri.getPort() != -1) {
                return "link is malformed";
            }
            host = host.toLowerCase(Locale.ROOT);
            if (!"t.me".equals(host) && !"telegram.me".equals(host)) {
                return "host is not allowed";
            }
            String path = uri.getPath();
            if (path == null || path.length() < 2) {
                return "link has no path";
            }
            return null;
        }
        return "scheme is not allowed";
    }

    public static void open(Context context, String url) {
        String error = validate(url);
        if (error != null) {
            throw new IllegalArgumentException("E_INVALID_ARGUMENT: " + error);
        }
        Uri uri = Uri.parse(url);
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        intent.setPackage(context.getPackageName());
        if (!(context instanceof android.app.Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException activityError) {
            Browser.openUrl(context, uri, false);
        }
    }
}
