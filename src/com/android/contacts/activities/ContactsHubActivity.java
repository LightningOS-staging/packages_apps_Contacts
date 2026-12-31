/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.activities;

import com.android.contacts.ContactSaveService;
import com.android.contacts.editor.ContactEditorFragment;
import com.android.contacts.list.ContactListFilter;
import com.android.contacts.list.UiIntentActions;
import com.android.contacts.model.AccountTypeManager;
import com.android.contacts.model.account.AccountInfo;
import com.android.contacts.util.concurrent.ContactsExecutors;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.List;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract.Contacts;
import android.provider.ContactsContract.Groups;
import android.provider.ContactsContract.Profile;
import android.telecom.TelecomManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.android.contacts.AppCompatContactsActivity;
import com.android.contacts.ContactPhotoManager;
import com.android.contacts.ContactPhotoManager.DefaultImageRequest;
import com.android.contacts.R;
import com.android.contacts.interactions.ExportDialogFragment;
import com.android.contacts.interactions.ImportDialogFragment;
import com.android.contacts.list.AccountFilterActivity;
import com.android.contacts.list.ContactListFilterController;
import com.android.contacts.logging.ScreenEvent.ScreenType;
import com.android.contacts.preference.ContactsPreferenceActivity;
import com.android.contacts.util.AccountFilterUtil;
import com.android.contacts.util.ImplicitIntentsUtil;
import com.android.contacts.util.PermissionsUtil;

public class ContactsHubActivity extends AppCompatContactsActivity {

    private static final int TAB_FAVORITES = 1;
    private static final int TAB_LABELS = 2;
    private static final int REQUEST_FILTER = 1;
    private static final int REQUEST_LINK_FIRST = 2;
    private static final int REQUEST_LINK_SECOND = 3;
    private static final String ACTION_LINKED = "com.android.contacts.HUB_LINKED";
    private static final String KEY_LINK_ID = "link_id";

    private int mTab;
    private LinearLayout mContent;
    private LinearLayout mRow;
    private long mLinkId;

    public static void openFavorites(Activity activity) {
        activity.startActivity(new Intent(activity, ContactsHubActivity.class)
                .putExtra(ExpressiveDock.EXTRA_TAB, TAB_FAVORITES));
    }

    public static void openMyInfo(Activity activity) {
        try (Cursor cursor = activity.getContentResolver().query(Profile.CONTENT_URI,
                new String[] {Profile._ID}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                ImplicitIntentsUtil.startQuickContact(activity, ContentUris.withAppendedId(
                        Contacts.CONTENT_URI, cursor.getLong(0)), ScreenType.ME_CONTACT);
                return;
            }
        }
        ImplicitIntentsUtil.startActivityInApp(activity,
                new Intent(Intent.ACTION_INSERT, Contacts.CONTENT_URI)
                        .putExtra(ContactEditorFragment.INTENT_EXTRA_NEW_LOCAL_PROFILE, true));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong(KEY_LINK_ID, mLinkId);
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(R.style.PeopleActivityTheme);
        super.onCreate(state);
        if (RequestPermissionsActivity.startPermissionActivityIfNeeded(this)) {
            return;
        }
        mTab = getIntent().getIntExtra(ExpressiveDock.EXTRA_TAB, TAB_FAVORITES);
        setContentView(R.layout.contacts_hub_activity);
        mContent = findViewById(R.id.hub_content);
        mLinkId = state == null ? 0 : state.getLong(KEY_LINK_ID);
        ExpressiveDock.bind(this, mTab);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mContent == null || !PermissionsUtil.hasContactsPermissions(this)) {
            return;
        }
        mContent.removeAllViews();
        mRow = null;
        final TextView title = findViewById(R.id.hub_title);
        if (mTab == TAB_FAVORITES) {
            title.setText(R.string.expressive_tab_favorites);
            showFavorites();
        } else if (mTab == TAB_LABELS) {
            title.setText(R.string.expressive_tab_labels);
            showLabels();
        } else {
            title.setText(R.string.expressive_tab_manage);
            showManage();
        }
    }

    private void showFavorites() {
        final ContactPhotoManager photos = ContactPhotoManager.getInstance(this);
        try (Cursor cursor = getContentResolver().query(Contacts.CONTENT_URI,
                new String[] {Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY,
                        Contacts.PHOTO_ID},
                Contacts.STARRED + "=1", null, Contacts.SORT_KEY_PRIMARY)) {
            while (cursor != null && cursor.moveToNext()) {
                final Uri uri = Contacts.getLookupUri(cursor.getLong(0), cursor.getString(1));
                final String name = cursor.getString(2);
                final ImageView photo = addTile(name, null,
                        () -> ImplicitIntentsUtil.startQuickContact(this, uri, ScreenType.UNKNOWN));
                photos.loadThumbnail(photo, cursor.getLong(3), false, true,
                        new DefaultImageRequest(name, cursor.getString(1), true));
            }
        }
        finishRow(R.string.expressive_favorites_empty);
    }

    private void showLabels() {
        try (Cursor cursor = getContentResolver().query(Groups.CONTENT_SUMMARY_URI,
                new String[] {Groups._ID, Groups.TITLE, Groups.SUMMARY_COUNT},
                Groups.DELETED + "=0 AND " + Groups.AUTO_ADD + "=0 AND " + Groups.FAVORITES + "=0",
                null, Groups.TITLE)) {
            while (cursor != null && cursor.moveToNext()) {
                final Uri uri = Uri.withAppendedPath(Groups.CONTENT_URI, cursor.getString(0));
                final int count = cursor.getInt(2);
                addTile(cursor.getString(1), getResources().getQuantityString(
                        R.plurals.expressive_label_count, count, count),
                        () -> startActivity(new Intent(this, PeopleActivity.class)
                                .setAction(Intent.ACTION_VIEW)
                                .setData(uri)))
                        .setImageResource(R.drawable.quantum_ic_label_vd_theme_24);
            }
        }
        finishRow(R.string.expressive_labels_empty);
        addRow(R.string.expressive_create_label, 0, () -> startActivity(
                new Intent(this, PeopleActivity.class)
                        .setAction(Intent.ACTION_INSERT)
                        .setType(Groups.CONTENT_TYPE)));
    }

    private void showManage() {
        addRow(R.string.expressive_duplicates, R.string.expressive_duplicates_summary,
                () -> startActivity(new Intent(this, DuplicatesActivity.class)));
        addRow(R.string.expressive_link_contacts, R.string.expressive_link_contacts_summary,
                () -> startActivityForResult(new Intent(Intent.ACTION_PICK, Contacts.CONTENT_URI)
                        .setPackage(getPackageName()), REQUEST_LINK_FIRST));
        addRow(R.string.expressive_my_info, 0, () -> openMyInfo(this));
        addRow(R.string.expressive_import, 0,
                () -> ImportDialogFragment.show(getFragmentManager()));
        addRow(R.string.expressive_export, 0, () -> ExportDialogFragment.show(
                getFragmentManager(), ContactsHubActivity.class,
                ExportDialogFragment.EXPORT_MODE_ALL_CONTACTS));
        addRow(R.string.menu_contacts_filter, 0,
                () -> startActivityForResult(
                        new Intent(this, AccountFilterActivity.class), REQUEST_FILTER));
        addAccountRows();
        addRow(R.string.menu_emergency_information_txt, 0,
                () -> ImplicitIntentsUtil.startActivityOutsideApp(this,
                        ImplicitIntentsUtil.getIntentForEmergencyInfo(this)));
        addRow(R.string.menu_blocked_numbers, 0, () -> startActivity(
                getSystemService(TelecomManager.class).createManageBlockedNumbersIntent()));
        addRow(R.string.menu_settings, 0, () -> startActivity(
                new Intent(this, ContactsPreferenceActivity.class)));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_FILTER) {
            AccountFilterUtil.handleAccountFilterResult(
                    ContactListFilterController.getInstance(this),
                    resultCode, data);
            return;
        }
        if (requestCode == REQUEST_LINK_FIRST && resultCode == RESULT_OK) {
            mLinkId = ContentUris.parseId(Contacts.lookupContact(
                    getContentResolver(), data.getData()));
            startActivityForResult(new Intent(this, ContactSelectionActivity.class)
                    .setAction(UiIntentActions.PICK_JOIN_CONTACT_ACTION)
                    .putExtra(UiIntentActions.TARGET_CONTACT_ID_EXTRA_KEY, mLinkId),
                    REQUEST_LINK_SECOND);
            return;
        }
        if (requestCode == REQUEST_LINK_SECOND && resultCode == RESULT_OK) {
            startService(ContactSaveService.createJoinContactsIntent(this, mLinkId,
                    ContentUris.parseId(data.getData()), ContactsHubActivity.class,
                    ACTION_LINKED));
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void addAccountRows() {
        final ViewGroup content = mContent;
        final int position = content.getChildCount();
        final ListenableFuture<List<AccountInfo>> accounts = AccountTypeManager.getInstance(this)
                .filterAccountsAsync(AccountTypeManager.drawerDisplayableFilter());
        accounts.addListener(() -> {
            if (isDestroyed() || position > content.getChildCount()) {
                return;
            }
            int index = position;
            for (AccountInfo account : Futures.getUnchecked(accounts)) {
                final String tag = account.getAccount().stringify();
                if (content.findViewWithTag(tag) != null) {
                    continue;
                }
                final View row = getLayoutInflater()
                        .inflate(R.layout.contacts_hub_row, content, false);
                row.setTag(tag);
                ((TextView) row.findViewById(R.id.tile_title))
                        .setText(account.getNameLabel());
                ((TextView) row.findViewById(R.id.tile_summary))
                        .setText(account.getTypeLabel());
                row.setOnClickListener(view -> {
                    ContactListFilterController.getInstance(this).setContactListFilter(
                            ContactListFilter.createAccountFilter(account.getAccount().type,
                                    account.getAccount().name, account.getAccount().dataSet,
                                    null), true);
                    finish();
                });
                content.addView(row, Math.min(index++, content.getChildCount()));
            }
        }, ContactsExecutors.newUiThreadExecutor());
    }

    private ImageView addTile(String title, String summary, Runnable action) {
        final LayoutInflater inflater = getLayoutInflater();
        if (mRow == null || mRow.getChildCount() == 2) {
            mRow = new LinearLayout(this);
            mContent.addView(mRow);
        }
        final View tile = inflater.inflate(R.layout.contacts_hub_tile, mRow, false);
        ((TextView) tile.findViewById(R.id.tile_title)).setText(title);
        final TextView second = tile.findViewById(R.id.tile_summary);
        second.setText(summary);
        second.setVisibility(summary == null ? View.GONE : View.VISIBLE);
        tile.setOnClickListener(view -> action.run());
        mRow.addView(tile);
        return tile.findViewById(R.id.tile_icon);
    }

    private void finishRow(int emptyText) {
        if (mRow == null) {
            final TextView empty = new TextView(this);
            empty.setText(emptyText);
            empty.setTextColor(getColor(R.color.expressive_on_surface_variant));
            empty.setPadding(dp(8), dp(24), dp(8), dp(24));
            mContent.addView(empty);
        } else if (mRow.getChildCount() == 1) {
            mRow.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        }
    }

    private void addRow(int title, int summary, Runnable action) {
        final View row = getLayoutInflater()
                .inflate(R.layout.contacts_hub_row, mContent, false);
        ((TextView) row.findViewById(R.id.tile_title)).setText(title);
        final TextView second = row.findViewById(R.id.tile_summary);
        if (summary == 0) {
            second.setVisibility(View.GONE);
        } else {
            second.setText(summary);
        }
        row.setOnClickListener(view -> action.run());
        mContent.addView(row);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
