/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.ContactsPage;

public interface Contacts {

    int MAX_PAGE_SIZE = 100;
    int MAX_OFFSET = 10_000;

    CompletableFuture<ContactsPage> list(int offset, int limit);
}
