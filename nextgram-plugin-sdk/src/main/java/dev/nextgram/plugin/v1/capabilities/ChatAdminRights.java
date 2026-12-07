/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class ChatAdminRights {

    private final boolean changeInfo;
    private final boolean postMessages;
    private final boolean editMessages;
    private final boolean deleteMessages;
    private final boolean banUsers;
    private final boolean inviteUsers;
    private final boolean pinMessages;
    private final boolean addAdmins;
    private final boolean anonymous;
    private final boolean manageCall;
    private final boolean manageTopics;

    private ChatAdminRights(Builder builder) {
        this.changeInfo = builder.changeInfo;
        this.postMessages = builder.postMessages;
        this.editMessages = builder.editMessages;
        this.deleteMessages = builder.deleteMessages;
        this.banUsers = builder.banUsers;
        this.inviteUsers = builder.inviteUsers;
        this.pinMessages = builder.pinMessages;
        this.addAdmins = builder.addAdmins;
        this.anonymous = builder.anonymous;
        this.manageCall = builder.manageCall;
        this.manageTopics = builder.manageTopics;
    }

    public static ChatAdminRights none() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean changeInfo() {
        return changeInfo;
    }

    public boolean postMessages() {
        return postMessages;
    }

    public boolean editMessages() {
        return editMessages;
    }

    public boolean deleteMessages() {
        return deleteMessages;
    }

    public boolean banUsers() {
        return banUsers;
    }

    public boolean inviteUsers() {
        return inviteUsers;
    }

    public boolean pinMessages() {
        return pinMessages;
    }

    public boolean addAdmins() {
        return addAdmins;
    }

    public boolean anonymous() {
        return anonymous;
    }

    public boolean manageCall() {
        return manageCall;
    }

    public boolean manageTopics() {
        return manageTopics;
    }

    public static final class Builder {

        private boolean changeInfo;
        private boolean postMessages;
        private boolean editMessages;
        private boolean deleteMessages;
        private boolean banUsers;
        private boolean inviteUsers;
        private boolean pinMessages;
        private boolean addAdmins;
        private boolean anonymous;
        private boolean manageCall;
        private boolean manageTopics;

        private Builder() {
        }

        public Builder changeInfo(boolean changeInfo) {
            this.changeInfo = changeInfo;
            return this;
        }

        public Builder postMessages(boolean postMessages) {
            this.postMessages = postMessages;
            return this;
        }

        public Builder editMessages(boolean editMessages) {
            this.editMessages = editMessages;
            return this;
        }

        public Builder deleteMessages(boolean deleteMessages) {
            this.deleteMessages = deleteMessages;
            return this;
        }

        public Builder banUsers(boolean banUsers) {
            this.banUsers = banUsers;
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

        public Builder addAdmins(boolean addAdmins) {
            this.addAdmins = addAdmins;
            return this;
        }

        public Builder anonymous(boolean anonymous) {
            this.anonymous = anonymous;
            return this;
        }

        public Builder manageCall(boolean manageCall) {
            this.manageCall = manageCall;
            return this;
        }

        public Builder manageTopics(boolean manageTopics) {
            this.manageTopics = manageTopics;
            return this;
        }

        public ChatAdminRights build() {
            return new ChatAdminRights(this);
        }
    }
}
