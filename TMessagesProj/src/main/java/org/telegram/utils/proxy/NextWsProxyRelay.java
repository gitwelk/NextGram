package org.telegram.utils.proxy;

import android.content.SharedPreferences;
import android.os.Build;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public final class NextWsProxyRelay {

    private static final String POOL_KEY = "next_ws_proxy_relay_pool";
    private static final String POOL_URL = "https://raw.githubusercontent.com/Flowseal/tg-ws-proxy/main/.github/cfproxy-domains.txt";
    private static final int PROBE_TIMEOUT = 4000;
    private static final int FETCH_TIMEOUT = 8000;

    private static final AtomicBoolean running = new AtomicBoolean();

    private NextWsProxyRelay() {
    }

    /**
     * Downloads the public relay domain list, probes it and applies the first domain that answers.
     * Returns the chosen domain, or an empty string when none of them did.
     */
    public static String download() {
        if (!NextWsProxy.isAvailable()) {
            return "";
        }
        if (!running.compareAndSet(false, true)) {
            return "";
        }
        try {
            List<String> domains = fetch();
            if (domains.isEmpty()) {
                domains = cached();
            }
            for (String domain : domains) {
                if (probe(domain)) {
                    NextWsProxy.applyRelay(domain);
                    return domain;
                }
            }
            return "";
        } finally {
            running.set(false);
        }
    }

    private static List<String> fetch() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(POOL_URL).openConnection();
            connection.setConnectTimeout(FETCH_TIMEOUT);
            connection.setReadTimeout(FETCH_TIMEOUT);
            connection.setRequestProperty("User-Agent", "NextGram");
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return Collections.emptyList();
            }
            List<String> domains = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String domain = line.trim().toLowerCase();
                    if (isDomain(domain) && !domains.contains(domain)) {
                        domains.add(domain);
                    }
                }
            }
            cache(domains);
            return domains;
        } catch (Exception ignored) {
            return Collections.emptyList();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static boolean probe(String domain) {
        SSLSocket socket = null;
        try {
            final String host = "kws2." + domain;
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[]{new X509TrustManager() {
                @Override
                public void checkClientTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public void checkServerTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }
            }}, new SecureRandom());
            socket = (SSLSocket) context.getSocketFactory().createSocket();
            socket.connect(new InetSocketAddress(host, 443), PROBE_TIMEOUT);
            socket.setSoTimeout(PROBE_TIMEOUT);
            if (Build.VERSION.SDK_INT >= 24) {
                SSLParameters parameters = socket.getSSLParameters();
                parameters.setServerNames(Collections.<javax.net.ssl.SNIServerName>singletonList(new javax.net.ssl.SNIHostName(host)));
                socket.setSSLParameters(parameters);
            }
            socket.startHandshake();
            return true;
        } catch (Exception ignored) {
            return false;
        } finally {
            if (socket != null) {
                try {
                    socket.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static List<String> cached() {
        SharedPreferences preferences = NextWsProxy.mainConfig();
        if (preferences == null) {
            return Collections.emptyList();
        }
        List<String> domains = new ArrayList<>();
        for (String line : preferences.getString(POOL_KEY, "").split("\n")) {
            String domain = line.trim();
            if (isDomain(domain)) {
                domains.add(domain);
            }
        }
        return domains;
    }

    private static void cache(List<String> domains) {
        if (domains.isEmpty()) {
            return;
        }
        SharedPreferences preferences = NextWsProxy.mainConfig();
        if (preferences != null) {
            StringBuilder value = new StringBuilder();
            for (String domain : domains) {
                if (value.length() > 0) {
                    value.append('\n');
                }
                value.append(domain);
            }
            preferences.edit().putString(POOL_KEY, value.toString()).apply();
        }
    }

    private static boolean isDomain(String value) {
        if (value.length() < 4 || value.indexOf('.') < 1) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '-')) {
                return false;
            }
        }
        return true;
    }
}
