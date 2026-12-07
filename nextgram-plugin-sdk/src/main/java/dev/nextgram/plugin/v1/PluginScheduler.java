/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

public interface PluginScheduler {

    void runOnMain(Runnable task);

    void runOnBackground(Runnable task);

    Cancellable schedule(Runnable task, long delayMs);

    Cancellable schedulePeriodic(Runnable task, long initialDelayMs, long periodMs);

    void cancelAll();
}
