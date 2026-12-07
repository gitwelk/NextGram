/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

public interface OutgoingMessageContext {

    int account();

    long dialogId();

    String text();

    java.util.List<dev.nextgram.plugin.v1.snapshots.MessageEntity> entities();

    void setText(String text);

    void setEntities(java.util.List<dev.nextgram.plugin.v1.snapshots.MessageEntity> entities);

    void cancel();

    boolean isCancelled();
}
