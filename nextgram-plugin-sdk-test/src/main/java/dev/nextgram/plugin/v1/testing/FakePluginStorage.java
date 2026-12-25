/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginStorage;

public final class FakePluginStorage implements PluginStorage {

    private final FakePluginPreferences global = new FakePluginPreferences();
    private final Map<Integer, FakePluginPreferences> accounts = new LinkedHashMap<>();
    private final File root;

    public FakePluginStorage() {
        this.root = new File(System.getProperty("java.io.tmpdir"), "ngp-test-" + System.nanoTime());
    }

    @Override
    public PluginPreferences global() {
        return global;
    }

    @Override
    public PluginPreferences account(int account) {
        return accounts.computeIfAbsent(account, ignored -> new FakePluginPreferences());
    }

    @Override
    public File filesDir() {
        File dir = new File(root, "files");
        dir.mkdirs();
        return dir;
    }

    @Override
    public File cacheDir() {
        File dir = new File(root, "cache");
        dir.mkdirs();
        return dir;
    }

    @Override
    public File accountFilesDir(int account) {
        File dir = new File(filesDir(), "accounts/" + account);
        dir.mkdirs();
        return dir;
    }
}
