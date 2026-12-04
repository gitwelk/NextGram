package dev.nextgram.plugin.internal;

public interface ChatRightsFacade {

    long dialogId();

    boolean isAdmin();

    boolean isCreator();

    boolean canPin();

    boolean canDelete();

    boolean canBan();

    boolean canInvite();

    boolean canPromote();

    boolean canManageTopics();
}
