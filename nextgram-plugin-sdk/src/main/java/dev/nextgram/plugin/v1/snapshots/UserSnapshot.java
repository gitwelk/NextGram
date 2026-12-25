/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.snapshots;

public final class UserSnapshot {

    private final long id;
    private final String displayName;
    private final String username;
    private final boolean bot;
    private final String firstName;
    private final String lastName;
    private final boolean verified;
    private final boolean premium;
    private final boolean scam;
    private final boolean fake;
    private final boolean mutualContact;
    private final boolean online;
    private final long lastSeenEpochSec;

    public UserSnapshot(long id, String displayName, String username, boolean bot) {
        this(id, displayName, username, bot, "", "", false, false, false, false, false, false, 0L);
    }

    public UserSnapshot(
            long id,
            String displayName,
            String username,
            boolean bot,
            String firstName,
            String lastName,
            boolean verified,
            boolean premium,
            boolean scam,
            boolean fake,
            boolean mutualContact,
            boolean online,
            long lastSeenEpochSec
    ) {
        this.id = id;
        this.displayName = displayName != null ? displayName : "";
        this.username = username;
        this.bot = bot;
        this.firstName = firstName != null ? firstName : "";
        this.lastName = lastName != null ? lastName : "";
        this.verified = verified;
        this.premium = premium;
        this.scam = scam;
        this.fake = fake;
        this.mutualContact = mutualContact;
        this.online = online;
        this.lastSeenEpochSec = Math.max(0L, lastSeenEpochSec);
    }

    public long id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String username() {
        return username;
    }

    public boolean bot() {
        return bot;
    }

    public String firstName() {
        return firstName;
    }

    public String lastName() {
        return lastName;
    }

    public boolean verified() {
        return verified;
    }

    public boolean premium() {
        return premium;
    }

    public boolean scam() {
        return scam;
    }

    public boolean fake() {
        return fake;
    }

    public boolean mutualContact() {
        return mutualContact;
    }

    public boolean online() {
        return online;
    }

    public long lastSeenEpochSec() {
        return lastSeenEpochSec;
    }
}
