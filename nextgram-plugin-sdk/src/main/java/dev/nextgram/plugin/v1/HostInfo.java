/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

public final class HostInfo {

    private final String versionName;
    private final int versionCode;
    private final int apiVersion;
    private final int androidSdk;

    public HostInfo(String versionName, int versionCode, int apiVersion, int androidSdk) {
        this.versionName = versionName;
        this.versionCode = versionCode;
        this.apiVersion = apiVersion;
        this.androidSdk = androidSdk;
    }

    public String versionName() {
        return versionName;
    }

    public int versionCode() {
        return versionCode;
    }

    public int apiVersion() {
        return apiVersion;
    }

    public int androidSdk() {
        return androidSdk;
    }
}
