/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.provider.ContactsContract.CommonDataKinds.Email;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.Contacts;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.android.contacts.AppCompatContactsActivity;
import com.android.contacts.ContactSaveService;
import com.android.contacts.R;
import com.android.contacts.util.DuplicateFinder;
import com.android.contacts.util.PermissionsUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DuplicatesActivity extends AppCompatContactsActivity {

    private static final String PREFS = "duplicates";
    private static final String KEY_KEPT = "kept_apart";
    private static final String ACTION_LINKED = "com.android.contacts.DUPLICATE_LINKED";

    private LinearLayout mContent;

    @Override
    protected void onCreate(Bundle state) {
        setTheme(R.style.PeopleActivityTheme);
        super.onCreate(state);
        setContentView(R.layout.contacts_hub_activity);
        findViewById(R.id.expressive_dock).setVisibility(View.GONE);
        ((TextView) findViewById(R.id.hub_title)).setText(R.string.expressive_duplicates);
        mContent = findViewById(R.id.hub_content);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!PermissionsUtil.hasContactsPermissions(this)) {
            finish();
            return;
        }
        load();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        load();
    }

    private void load() {
        final Set<String> kept = new HashSet<>(prefs().getStringSet(KEY_KEPT, new HashSet<>()));
        new AsyncTask<Void, Void, List<DuplicateFinder.Pair>>() {
            private final Map<Long, String> mNames = new HashMap<>();

            @Override
            protected List<DuplicateFinder.Pair> doInBackground(Void... unused) {
                final DuplicateFinder finder = new DuplicateFinder();
                scan(finder, Phone.CONTENT_URI, Phone.NUMBER, true, mNames);
                scan(finder, Email.CONTENT_URI, Email.ADDRESS, false, mNames);
                final List<DuplicateFinder.Pair> pairs = new ArrayList<>(finder.pairs());
                pairs.removeIf(pair -> kept.contains(pair.key()));
                return pairs;
            }

            @Override
            protected void onPostExecute(List<DuplicateFinder.Pair> pairs) {
                if (!isDestroyed()) {
                    show(pairs, mNames);
                }
            }
        }.execute();
    }

    private void scan(DuplicateFinder finder, Uri uri, String column, boolean phone,
            Map<Long, String> names) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[] {Phone.CONTACT_ID, column, Contacts.DISPLAY_NAME_PRIMARY},
                null, null, null)) {
            while (cursor != null && cursor.moveToNext()) {
                names.put(cursor.getLong(0), cursor.getString(2));
                finder.add(cursor.getLong(0), cursor.getString(1), phone);
            }
        }
    }

    private void show(List<DuplicateFinder.Pair> pairs, Map<Long, String> names) {
        mContent.removeAllViews();
        if (pairs.isEmpty()) {
            final TextView empty = new TextView(this);
            empty.setText(R.string.expressive_duplicates_empty);
            empty.setTextColor(getColor(R.color.expressive_on_surface_variant));
            mContent.addView(empty);
            return;
        }
        for (DuplicateFinder.Pair pair : pairs) {
            final View card = getLayoutInflater()
                    .inflate(R.layout.contacts_duplicate_card, mContent, false);
            ((TextView) card.findViewById(R.id.duplicate_names))
                    .setText(names.get(pair.first) + " + " + names.get(pair.second));
            ((TextView) card.findViewById(R.id.duplicate_reason)).setText(pair.phone
                    ? R.string.expressive_duplicates_phone : R.string.expressive_duplicates_email);
            card.findViewById(R.id.duplicate_link).setOnClickListener(view -> {
                view.setEnabled(false);
                startService(ContactSaveService.createJoinContactsIntent(this, pair.first,
                        pair.second, DuplicatesActivity.class, ACTION_LINKED));
                mContent.removeView(card);
            });
            card.findViewById(R.id.duplicate_keep).setOnClickListener(view -> {
                final Set<String> kept =
                        new HashSet<>(prefs().getStringSet(KEY_KEPT, new HashSet<>()));
                kept.add(pair.key());
                prefs().edit().putStringSet(KEY_KEPT, kept).apply();
                mContent.removeView(card);
            });
            mContent.addView(card);
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }
}
