/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ContactsPage {

    private final List<ContactSnapshot> contacts;
    private final int offset;
    private final boolean hasMore;

    public ContactsPage(List<ContactSnapshot> contacts, int offset, boolean hasMore) {
        this.contacts = contacts == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(contacts));
        this.offset = offset;
        this.hasMore = hasMore;
    }

    public List<ContactSnapshot> contacts() {
        return contacts;
    }

    public int offset() {
        return offset;
    }

    public boolean hasMore() {
        return hasMore;
    }
}
