/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

public interface Events {

    <T extends Event> Subscription subscribe(Class<T> type, EventListener<T> listener);

    <T extends Event> Subscription subscribe(Class<T> type, EventPriority priority, EventListener<T> listener);
}
