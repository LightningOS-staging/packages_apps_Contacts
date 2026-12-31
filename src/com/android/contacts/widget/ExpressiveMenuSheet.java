/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.widget;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.view.Window;

import com.android.contacts.R;

import java.util.ArrayList;
import java.util.List;

public final class ExpressiveMenuSheet {

  private static final int ITEM_MORE = Menu.FIRST + 1000;

  public static void collapse(Activity activity, Menu menu, int... keep) {
    menu.removeItem(ITEM_MORE);
    List<MenuItem> hidden = new ArrayList<>();
    for (int i = 0; i < menu.size(); i++) {
      MenuItem item = menu.getItem(i);
      boolean kept = false;
      for (int id : keep) {
        kept |= item.getItemId() == id;
      }
      if (!kept && item.isVisible()) {
        item.setVisible(false);
        hidden.add(item);
      }
    }
    if (hidden.isEmpty()) {
      return;
    }
    menu.add(Menu.NONE, ITEM_MORE, Menu.CATEGORY_SECONDARY, R.string.expressive_more)
        .setIcon(R.drawable.quantum_ic_more_vert_vd_theme_24)
        .setOnMenuItemClickListener(more -> {
          show(activity, hidden);
          return true;
        })
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
  }

  private static void show(Activity activity, List<MenuItem> items) {
    CharSequence[] titles = new CharSequence[items.size()];
    for (int i = 0; i < titles.length; i++) {
      titles[i] = items.get(i).getTitle();
    }
    AlertDialog dialog = new AlertDialog.Builder(activity)
        .setItems(titles, (shown, which) ->
            activity.onMenuItemSelected(Window.FEATURE_OPTIONS_PANEL, items.get(which)))
        .show();
    dialog.getWindow().setGravity(Gravity.BOTTOM);
    dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT);
  }

  private ExpressiveMenuSheet() {}
}
