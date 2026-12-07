/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class AccountEvent implements Event {

    public enum Type {
        STARTED,
        STOPPED
    }

    private final int account;
    private final Type type;
    private final long timestamp;

    public AccountEvent(int account, Type type, long timestamp) {
        this.account = account;
        this.type = type;
        this.timestamp = timestamp;
    }

    public Type type() {
        return type;
    }

    @Override
    public int account() {
        return account;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
