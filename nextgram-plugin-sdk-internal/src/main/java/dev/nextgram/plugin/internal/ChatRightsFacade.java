/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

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
