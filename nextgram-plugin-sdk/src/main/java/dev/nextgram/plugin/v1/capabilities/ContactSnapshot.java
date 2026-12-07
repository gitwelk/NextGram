/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ContactSnapshot {

    private static final int MAX_NAME_LENGTH = 256;
    private static final int MAX_PHONE_LENGTH = 32;
    private static final int MAX_PHONES = 8;

    private final long id;
    private final String displayName;
    private final List<String> phoneNumbers;

    public ContactSnapshot(long id, String displayName, List<String> phoneNumbers) {
        this.id = id;
        this.displayName = bounded(displayName, MAX_NAME_LENGTH);
        this.phoneNumbers = immutablePhones(phoneNumbers);
    }

    public long id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public List<String> phoneNumbers() {
        return phoneNumbers;
    }

    private static String bounded(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static List<String> immutablePhones(List<String> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (String phone : source) {
            if (phone == null || phone.isEmpty()) {
                continue;
            }
            result.add(bounded(phone, MAX_PHONE_LENGTH));
            if (result.size() >= MAX_PHONES) {
                break;
            }
        }
        return Collections.unmodifiableList(result);
    }
}
