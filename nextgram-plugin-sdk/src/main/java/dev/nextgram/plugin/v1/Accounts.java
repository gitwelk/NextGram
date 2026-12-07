/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;

import dev.nextgram.plugin.v1.snapshots.AccountSnapshot;

public interface Accounts {

    List<AccountSnapshot> list();

    int current();
}
