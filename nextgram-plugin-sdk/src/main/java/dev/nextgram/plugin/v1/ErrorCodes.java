/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class ErrorCodes {

    public static final String E_MANIFEST = "E_MANIFEST";
    public static final String E_FORMAT = "E_FORMAT";
    public static final String E_PERMISSION = "E_PERMISSION";
    public static final String E_PLATFORM = "E_PLATFORM";
    public static final String E_PAYLOAD = "E_PAYLOAD";
    public static final String E_DEX = "E_DEX";
    public static final String E_SIGNATURE = "E_SIGNATURE";
    public static final String E_UNSIGNED = "E_UNSIGNED";
    public static final String E_KEY_MISMATCH = "E_KEY_MISMATCH";
    public static final String E_DOWNGRADE = "E_DOWNGRADE";
    public static final String E_TOO_LARGE = "E_TOO_LARGE";
    public static final String E_UNSAFE_PATH = "E_UNSAFE_PATH";
    public static final String E_DUPLICATE_ENTRY = "E_DUPLICATE_ENTRY";
    public static final String E_UNSUPPORTED = "E_UNSUPPORTED";
    public static final String E_UNSUPPORTED_KIND = "E_UNSUPPORTED_KIND";
    public static final String E_UNSUPPORTED_API = "E_UNSUPPORTED_API";
    public static final String E_INVALID_ARGUMENT = "E_INVALID_ARGUMENT";
    public static final String E_TELEGRAM = "E_TELEGRAM";
    public static final String E_TIMEOUT = "E_TIMEOUT";
    public static final String E_RATE_LIMITED = "E_RATE_LIMITED";
    public static final String E_LIMIT = "E_LIMIT";
    public static final String E_BRIDGE = "E_BRIDGE";
    public static final String E_PROTOCOL = "E_PROTOCOL";
    public static final String E_SANDBOX = "E_SANDBOX";
    public static final String E_NOT_FOUND = "E_NOT_FOUND";
    public static final String E_NETWORK = "E_NETWORK";
    public static final String E_STORAGE = "E_STORAGE";

    private static final Set<String> ALL = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            E_MANIFEST,
            E_FORMAT,
            E_PERMISSION,
            E_PLATFORM,
            E_PAYLOAD,
            E_DEX,
            E_SIGNATURE,
            E_UNSIGNED,
            E_KEY_MISMATCH,
            E_DOWNGRADE,
            E_TOO_LARGE,
            E_UNSAFE_PATH,
            E_DUPLICATE_ENTRY,
            E_UNSUPPORTED,
            E_UNSUPPORTED_KIND,
            E_UNSUPPORTED_API,
            E_INVALID_ARGUMENT,
            E_TELEGRAM,
            E_TIMEOUT,
            E_RATE_LIMITED,
            E_LIMIT,
            E_BRIDGE,
            E_PROTOCOL,
            E_SANDBOX,
            E_NOT_FOUND,
            E_NETWORK,
            E_STORAGE
    )));

    private ErrorCodes() {
    }

    public static Set<String> all() {
        return ALL;
    }
}
