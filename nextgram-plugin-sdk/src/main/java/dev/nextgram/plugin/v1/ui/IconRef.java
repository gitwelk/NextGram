/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.Objects;

public final class IconRef {

    private final String hostName;
    private final String assetPath;

    private IconRef(String hostName, String assetPath) {
        this.hostName = hostName;
        this.assetPath = assetPath;
    }

    public static IconRef host(String name) {
        return new IconRef(Objects.requireNonNull(name, "name"), null);
    }

    public static IconRef asset(String path) {
        return new IconRef(null, Objects.requireNonNull(path, "path"));
    }

    public String hostName() {
        return hostName;
    }

    public String assetPath() {
        return assetPath;
    }

    public boolean isAsset() {
        return assetPath != null;
    }
}
