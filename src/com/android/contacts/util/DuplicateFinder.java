/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DuplicateFinder {

    private static final int PHONE_MATCH_DIGITS = 9;

    public static final class Pair {
        public final long first;
        public final long second;
        public final boolean phone;

        Pair(long first, long second, boolean phone) {
            this.first = first;
            this.second = second;
            this.phone = phone;
        }

        public String key() {
            return first + ":" + second;
        }
    }

    private final Map<String, Long> mSeen = new HashMap<>();
    private final Map<String, Pair> mPairs = new LinkedHashMap<>();

    public void add(long contactId, String value, boolean phone) {
        final String key = phone ? phoneKey(value) : emailKey(value);
        if (key == null) {
            return;
        }
        final Long other = mSeen.putIfAbsent(key, contactId);
        if (other == null || other == contactId) {
            return;
        }
        final Pair pair = new Pair(Math.min(other, contactId), Math.max(other, contactId), phone);
        mPairs.putIfAbsent(pair.key(), pair);
    }

    public List<Pair> pairs() {
        return new ArrayList<>(mPairs.values());
    }

    private static String phoneKey(String value) {
        if (value == null) {
            return null;
        }
        final StringBuilder digits = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            final char c = value.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            }
        }
        if (digits.length() < 6) {
            return null;
        }
        return "p" + digits.substring(Math.max(0, digits.length() - PHONE_MATCH_DIGITS));
    }

    private static String emailKey(String value) {
        if (value == null || value.indexOf('@') < 0) {
            return null;
        }
        return "e" + value.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
