/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;

public interface Services {

    <T> Registration register(ServiceKey<T> key, T provider);

    <T> T get(ServiceKey<T> key);

    <T> List<T> all(ServiceKey<T> key);

    <T> void select(ServiceKey<T> key, String providerId);
}
