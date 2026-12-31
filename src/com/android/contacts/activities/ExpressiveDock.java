/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.activities;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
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

    private static final int[][] ICONS = {
        {R.drawable.expressive_ic_person_outline, R.drawable.quantum_ic_person_vd_theme_24},
        {R.drawable.quantum_ic_star_border_vd_theme_24, R.drawable.quantum_ic_star_vd_theme_24},
        {R.drawable.expressive_ic_label_outline, R.drawable.quantum_ic_label_vd_theme_24},
        {R.drawable.quantum_ic_settings_vd_theme_24, R.drawable.quantum_ic_settings_vd_theme_24},
    };

    private static int sShown;

    static void bind(Activity activity, int current) {
        for (int i = 0; i < TABS.length; i++) {
            final int tab = i;
            final TextView item = activity.findViewById(TABS[i]);
            item.setSelected(i == current);
            item.setText(i == current ? (CharSequence) item.getTag() : null);
            item.setCompoundDrawablePadding(
                    i == current ? item.getPaddingStart() / 2 : 0);
            item.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    ICONS[i][i == current ? 1 : 0], 0, 0, 0);
            SlidingPill.squashOnPress(item,
                    () -> ((View) item.getParent()).getBackground().invalidateSelf());
            item.setOnClickListener(view -> {
                if (tab == current) {
                    SlidingPill.pop(item);
                }
                open(activity, current, tab);
            });
        }
        final View dock = activity.findViewById(R.id.expressive_dock);
        final SlidingPill pill = new SlidingPill(dock.getBackground(),
                dock.getContext().getDrawable(R.drawable.expressive_dock_item));
        dock.setBackground(pill);
        dock.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (dock.hasWindowFocus()) {
                slide(dock, pill, current);
            } else {
                pill.snapTo(dock.findViewById(TABS[sShown]));
            }
        });
        dock.getViewTreeObserver().addOnWindowFocusChangeListener(focused -> {
            if (focused) {
                slide(dock, pill, current);
            }
        });
    }

    private static void slide(View dock, SlidingPill pill, int current) {
        final View item = dock.findViewById(TABS[current]);
        if (item.getWidth() == 0) {
            return;
        }
        if (sShown != current) {
            pill.snapTo(dock.findViewById(TABS[sShown]));
            final ViewGroup parent = (ViewGroup) dock.getParent();
            for (int i = 0; i < parent.getChildCount(); i++) {
                if (parent.getChildAt(i) != dock) {
                    SlidingPill.slideIn(parent.getChildAt(i), current > sShown);
                }
            }
            SlidingPill.pop((TextView) item);
            sShown = current;
        }
        pill.slideTo(item);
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
