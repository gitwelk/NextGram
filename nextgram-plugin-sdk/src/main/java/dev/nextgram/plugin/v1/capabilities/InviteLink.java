/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class InviteLink {

    private final String link;
    private final String title;
    private final long creatorId;
    private final long date;
    private final long expireDate;
    private final int usageLimit;
    private final int usage;
    private final boolean requestNeeded;
    private final boolean revoked;

    public InviteLink(
            String link,
            String title,
            long creatorId,
            long date,
            long expireDate,
            int usageLimit,
            int usage,
            boolean requestNeeded,
            boolean revoked
    ) {
        this.link = link != null ? link : "";
        this.title = title != null ? title : "";
        this.creatorId = creatorId;
        this.date = date;
        this.expireDate = expireDate;
        this.usageLimit = usageLimit;
        this.usage = usage;
        this.requestNeeded = requestNeeded;
        this.revoked = revoked;
    }

    public String link() {
        return link;
    }

    public String title() {
        return title;
    }

    public long creatorId() {
        return creatorId;
    }

    public long date() {
        return date;
    }

    public long expireDate() {
        return expireDate;
    }

    public int usageLimit() {
        return usageLimit;
    }

    public int usage() {
        return usage;
    }

    public boolean requestNeeded() {
        return requestNeeded;
    }

    public boolean revoked() {
        return revoked;
    }
}
