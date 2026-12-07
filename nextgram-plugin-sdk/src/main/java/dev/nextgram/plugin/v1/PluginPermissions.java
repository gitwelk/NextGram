/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.Set;

public interface PluginPermissions {

    boolean isGranted(String permission);

    void require(String permission) throws PermissionDeniedException;

    Set<String> granted();
}
