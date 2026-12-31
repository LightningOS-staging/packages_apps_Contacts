/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.activities;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import com.android.contacts.R;

final class ExpressiveDock {

    static final String EXTRA_TAB = "tab";

    private static final int[] TABS = {
        R.id.expressive_tab_people,
        R.id.expressive_tab_favorites,
        R.id.expressive_tab_labels,
        R.id.expressive_tab_manage,
    };

    static void bind(Activity activity, int current) {
        for (int i = 0; i < TABS.length; i++) {
            final int tab = i;
            final TextView item = activity.findViewById(TABS[i]);
            item.setSelected(i == current);
            item.setText(i == current ? (CharSequence) item.getTag() : null);
            item.setCompoundDrawablePadding(
                    i == current ? item.getPaddingStart() / 2 : 0);
            item.setOnClickListener(view -> open(activity, current, tab));
        }
    }

    private static void open(Activity activity, int current, int tab) {
        if (tab == current) {
            return;
        }
        if (tab == 0) {
            activity.finish();
        } else {
            activity.startActivity(new Intent(activity, ContactsHubActivity.class)
                    .putExtra(EXTRA_TAB, tab));
            if (current != 0) {
                activity.finish();
            }
        }
        activity.overridePendingTransition(0, 0);
    }

    private ExpressiveDock() {}
}
