package dev.nextgram.plugin.internal;

public interface NavigationFacade {

    void openChat(long dialogId);

    void openProfile(long userId);

    void openSettings();

    void openChatEdit(long dialogId);

    void openMembers(long dialogId);

    void openInviteLinks(long dialogId);
}
