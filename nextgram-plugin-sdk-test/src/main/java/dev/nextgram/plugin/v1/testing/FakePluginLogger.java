/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.PluginLogger;

public final class FakePluginLogger implements PluginLogger {

    public record Entry(String level, String message, Throwable error) {
    }

    private final List<Entry> entries = new ArrayList<>();

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    @Override
    public void debug(String message, Object... args) {
        entries.add(new Entry("debug", message, null));
    }

    @Override
    public void info(String message, Object... args) {
        entries.add(new Entry("info", message, null));
    }

    @Override
    public void warn(String message, Object... args) {
        entries.add(new Entry("warn", message, null));
    }

    @Override
    public void error(String message, Throwable error) {
        entries.add(new Entry("error", message, error));
    }
}
