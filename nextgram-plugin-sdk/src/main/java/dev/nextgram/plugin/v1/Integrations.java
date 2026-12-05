package dev.nextgram.plugin.v1;

public interface Integrations {

    Clipboard clipboard();

    Location location();

    Contacts contacts();

    WebSockets webSockets();
}
