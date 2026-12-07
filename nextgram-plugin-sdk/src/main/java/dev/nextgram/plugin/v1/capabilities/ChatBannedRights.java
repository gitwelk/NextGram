/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class ChatBannedRights {

    private final boolean viewMessages;
    private final boolean sendMessages;
    private final boolean sendMedia;
    private final boolean sendStickers;
    private final boolean sendGifs;
    private final boolean sendGames;
    private final boolean sendInline;
    private final boolean embedLinks;
    private final boolean sendPolls;
    private final boolean changeInfo;
    private final boolean inviteUsers;
    private final boolean pinMessages;
    private final boolean manageTopics;
    private final long untilDate;

    private ChatBannedRights(Builder builder) {
        this.viewMessages = builder.viewMessages;
        this.sendMessages = builder.sendMessages;
        this.sendMedia = builder.sendMedia;
        this.sendStickers = builder.sendStickers;
        this.sendGifs = builder.sendGifs;
        this.sendGames = builder.sendGames;
        this.sendInline = builder.sendInline;
        this.embedLinks = builder.embedLinks;
        this.sendPolls = builder.sendPolls;
        this.changeInfo = builder.changeInfo;
        this.inviteUsers = builder.inviteUsers;
        this.pinMessages = builder.pinMessages;
        this.manageTopics = builder.manageTopics;
        this.untilDate = builder.untilDate;
    }

    public static ChatBannedRights none() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean viewMessages() {
        return viewMessages;
    }

    public boolean sendMessages() {
        return sendMessages;
    }

    public boolean sendMedia() {
        return sendMedia;
    }

    public boolean sendStickers() {
        return sendStickers;
    }

    public boolean sendGifs() {
        return sendGifs;
    }

    public boolean sendGames() {
        return sendGames;
    }

    public boolean sendInline() {
        return sendInline;
    }

    public boolean embedLinks() {
        return embedLinks;
    }

    public boolean sendPolls() {
        return sendPolls;
    }

    public boolean changeInfo() {
        return changeInfo;
    }

    public boolean inviteUsers() {
        return inviteUsers;
    }

    public boolean pinMessages() {
        return pinMessages;
    }

    public boolean manageTopics() {
        return manageTopics;
    }

    public long untilDate() {
        return untilDate;
    }

    public static final class Builder {

        private boolean viewMessages;
        private boolean sendMessages;
        private boolean sendMedia;
        private boolean sendStickers;
        private boolean sendGifs;
        private boolean sendGames;
        private boolean sendInline;
        private boolean embedLinks;
        private boolean sendPolls;
        private boolean changeInfo;
        private boolean inviteUsers;
        private boolean pinMessages;
        private boolean manageTopics;
        private long untilDate;

        private Builder() {
        }

        public Builder viewMessages(boolean viewMessages) {
            this.viewMessages = viewMessages;
            return this;
        }

        public Builder sendMessages(boolean sendMessages) {
            this.sendMessages = sendMessages;
            return this;
        }

        public Builder sendMedia(boolean sendMedia) {
            this.sendMedia = sendMedia;
            return this;
        }

        public Builder sendStickers(boolean sendStickers) {
            this.sendStickers = sendStickers;
            return this;
        }

        public Builder sendGifs(boolean sendGifs) {
            this.sendGifs = sendGifs;
            return this;
        }

        public Builder sendGames(boolean sendGames) {
            this.sendGames = sendGames;
            return this;
        }

        public Builder sendInline(boolean sendInline) {
            this.sendInline = sendInline;
            return this;
        }

        public Builder embedLinks(boolean embedLinks) {
            this.embedLinks = embedLinks;
            return this;
        }

        public Builder sendPolls(boolean sendPolls) {
            this.sendPolls = sendPolls;
            return this;
        }

        public Builder changeInfo(boolean changeInfo) {
            this.changeInfo = changeInfo;
            return this;
        }

        public Builder inviteUsers(boolean inviteUsers) {
            this.inviteUsers = inviteUsers;
            return this;
        }

        public Builder pinMessages(boolean pinMessages) {
            this.pinMessages = pinMessages;
            return this;
        }

        public Builder manageTopics(boolean manageTopics) {
            this.manageTopics = manageTopics;
            return this;
        }

        public Builder untilDate(long untilDate) {
            this.untilDate = untilDate;
            return this;
        }

        public ChatBannedRights build() {
            return new ChatBannedRights(this);
        }
    }
}
