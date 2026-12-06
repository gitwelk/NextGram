package dev.nextgram.builtin.nextwsproxy;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.utils.proxy.NextWsProxy;
import org.telegram.utils.proxy.NextWsProxyRelay;

import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class NextWsProxySettings extends AbstractSettingsScreen {

    private static final String KEY = "enabled";
    private static final String RELAY_KEY = "relay";
    private static final String WEB_FIRST_KEY = "web_first";
    private static final String DOWNLOAD_KEY = "download";

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return LocaleController.getString(R.string.NextWsProxyTitle);
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        context.preferences().put(KEY, NextWsProxy.isEnabled());
        context.preferences().put(RELAY_KEY, NextWsProxy.relayDomain());
        context.preferences().put(WEB_FIRST_KEY, NextWsProxy.webFirst());
        return SettingsSpec.builder()
                .switchRow(
                        KEY,
                        LocaleController.getString(R.string.NextWsProxyEnabled),
                        LocaleController.getString(R.string.NextWsProxyEnabledInfo),
                        NextWsProxy.isEnabled(),
                        IconRef.host("msg_settings_old")
                )
                .switchRow(
                        WEB_FIRST_KEY,
                        LocaleController.getString(R.string.NextWsProxyWebFirst),
                        LocaleController.getString(R.string.NextWsProxyWebFirstInfo),
                        NextWsProxy.webFirst()
                )
                .textRow(
                        RELAY_KEY,
                        LocaleController.getString(R.string.NextWsProxyRelayTitle),
                        NextWsProxy.relayDomain()
                )
                .buttonRow(
                        DOWNLOAD_KEY,
                        LocaleController.getString(R.string.NextWsProxyDownload),
                        this::download
                )
                .infoRow(LocaleController.getString(R.string.NextWsProxyRelayInfo))
                .infoRow(LocaleController.getString(R.string.NextWsProxySettingsInfo))
                .infoRow(LocaleController.getString(R.string.NextWsProxyStatus) + ": " + statusText())
                .build();
    }

    @Override
    public void onChanged(String key) {
        if (context == null) {
            return;
        }
        if (KEY.equals(key)) {
            NextWsProxy.setEnabled(context.preferences().getBoolean(KEY, true));
        } else if (WEB_FIRST_KEY.equals(key)) {
            NextWsProxy.setWebFirst(context.preferences().getBoolean(WEB_FIRST_KEY, false));
        } else if (RELAY_KEY.equals(key)) {
            NextWsProxy.setRelayDomain(context.preferences().getString(RELAY_KEY, ""));
        }
    }

    private void download(SettingsContext context) {
        final PluginUi ui = context.ui();
        ui.showToast(LocaleController.getString(R.string.NextWsProxyDownloading));
        Thread thread = new Thread(() -> {
            final String chosen = NextWsProxyRelay.download();
            AndroidUtilities.runOnUIThread(() -> {
                if (chosen.isEmpty()) {
                    ui.showToast(LocaleController.getString(R.string.NextWsProxyDownloadFailed));
                } else {
                    ui.showToast(LocaleController.formatString(R.string.NextWsProxyDownloadDone, chosen));
                }
            });
        }, "next-ws-domains");
        thread.setDaemon(true);
        thread.start();
    }

    private static String statusText() {
        if (!NextWsProxy.isAvailable()) {
            return LocaleController.getString(R.string.NextWsProxyUnavailable);
        }
        return LocaleController.getString(NextWsProxy.isEnabled()
                ? R.string.NextWsProxyStatusOn
                : R.string.NextWsProxyStatusOff);
    }
}
