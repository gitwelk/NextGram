/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.Cancellable;
import dev.nextgram.plugin.v1.PluginScheduler;

public final class FakePluginScheduler implements PluginScheduler {

    public static final class ScheduledTask {
        private final Runnable task;
        private final long delayMs;
        private final long periodMs;
        private boolean cancelled;

        ScheduledTask(Runnable task, long delayMs, long periodMs) {
            this.task = task;
            this.delayMs = delayMs;
            this.periodMs = periodMs;
        }

        public long delayMs() {
            return delayMs;
        }

        public long periodMs() {
            return periodMs;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void run() {
            if (!cancelled) {
                task.run();
            }
        }

        void cancel() {
            cancelled = true;
        }
    }

    private final List<ScheduledTask> tasks = new ArrayList<>();

    public List<ScheduledTask> pendingTasks() {
        return Collections.unmodifiableList(tasks);
    }

    public void runAll() {
        List<ScheduledTask> snapshot = new ArrayList<>(tasks);
        for (ScheduledTask task : snapshot) {
            if (!task.isCancelled()) {
                if (task.periodMs() == 0) {
                    tasks.remove(task);
                }
                task.run();
            }
        }
    }

    @Override
    public void runOnMain(Runnable task) {
        task.run();
    }

    @Override
    public void runOnBackground(Runnable task) {
        task.run();
    }

    @Override
    public Cancellable schedule(Runnable task, long delayMs) {
        ScheduledTask entry = new ScheduledTask(task, delayMs, 0);
        tasks.add(entry);
        return handle(entry);
    }

    @Override
    public Cancellable schedulePeriodic(Runnable task, long initialDelayMs, long periodMs) {
        ScheduledTask entry = new ScheduledTask(task, initialDelayMs, Math.max(1, periodMs));
        tasks.add(entry);
        return handle(entry);
    }

    @Override
    public void cancelAll() {
        for (ScheduledTask task : tasks) {
            task.cancel();
        }
        tasks.clear();
    }

    private Cancellable handle(ScheduledTask entry) {
        return new Cancellable() {
            @Override
            public void cancel() {
                entry.cancel();
                tasks.remove(entry);
            }

            @Override
            public boolean isCancelled() {
                return entry.isCancelled();
            }
        };
    }
}
