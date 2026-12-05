package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.Clipboard;
import dev.nextgram.plugin.v1.Contacts;
import dev.nextgram.plugin.v1.Integrations;
import dev.nextgram.plugin.v1.Location;
import dev.nextgram.plugin.v1.WebSockets;

final class PluginIntegrationsImpl implements Integrations {

    private final Clipboard clipboard;
    private final Location location;
    private final Contacts contacts;
    private final PluginWebSocketImpl webSockets;

    PluginIntegrationsImpl(
            Clipboard clipboard,
            Location location,
            Contacts contacts,
            PluginWebSocketImpl webSockets
    ) {
        this.clipboard = clipboard;
        this.location = location;
        this.contacts = contacts;
        this.webSockets = webSockets;
    }

    @Override
    public Clipboard clipboard() {
        return clipboard;
    }

    @Override
    public Location location() {
        return location;
    }

    @Override
    public Contacts contacts() {
        return contacts;
    }

    @Override
    public WebSockets webSockets() {
        return webSockets;
    }

    void onAppBackgrounded() {
        webSockets.onAppBackgrounded();
    }

    void onPermissionRevoked(String permission) {
        webSockets.onPermissionRevoked(permission);
    }
}
