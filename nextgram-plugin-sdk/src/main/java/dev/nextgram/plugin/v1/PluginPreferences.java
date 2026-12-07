/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.Map;
import java.util.Set;

public interface PluginPreferences {

    boolean getBoolean(String key, boolean fallback);

    int getInt(String key, int fallback);

    long getLong(String key, long fallback);

    String getString(String key, String fallback);

    Set<String> getStringSet(String key, Set<String> fallback);

    void put(String key, Object value);

    void remove(String key);

    void clear();

    Map<String, ?> getAll();

    void apply();

    void commit();
}
