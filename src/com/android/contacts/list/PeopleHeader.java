/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.list;

import android.app.Activity;
import android.database.Cursor;
import android.provider.ContactsContract.Contacts;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.android.contacts.ContactPhotoManager;
import com.android.contacts.ContactPhotoManager.DefaultImageRequest;
import com.android.contacts.R;
import com.android.contacts.activities.ContactsHubActivity;
import com.android.contacts.logging.ScreenEvent.ScreenType;
import com.android.contacts.util.ImplicitIntentsUtil;
import com.android.contacts.util.PermissionsUtil;
import com.android.contacts.widget.ExpressiveShapes;

final class PeopleHeader {

    private final Activity mActivity;
    private final View mView;

    PeopleHeader(Activity activity, ViewGroup parent, Runnable search) {
        mActivity = activity;
        mView = LayoutInflater.from(activity).inflate(R.layout.people_header, parent, false);
        parent.addView(mView);
        mView.findViewById(R.id.people_search).setOnClickListener(view -> search.run());
        mView.findViewById(R.id.people_all_favorites).setOnClickListener(
                view -> ContactsHubActivity.openFavorites(activity));
        final View me = mView.findViewById(R.id.people_me);
        ExpressiveShapes.clip(me, 2);
        me.setOnClickListener(view -> ContactsHubActivity.openMyInfo(activity));
        loadFavorites();
    }

    void setVisible(boolean visible) {
        mView.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    void bind(boolean searching, int count) {
        setVisible(!searching);
        ((TextView) mView.findViewById(R.id.people_count)).setText(mActivity.getResources()
                .getQuantityString(R.plurals.expressive_contact_count, count, count));
    }

    void loadFavorites() {
        final ViewGroup strip = mView.findViewById(R.id.people_favorites);
        strip.removeAllViews();
        if (PermissionsUtil.hasContactsPermissions(mActivity)) {
            try (Cursor cursor = mActivity.getContentResolver().query(Contacts.CONTENT_URI,
                    new String[] {Contacts._ID, Contacts.LOOKUP_KEY,
                            Contacts.DISPLAY_NAME_PRIMARY, Contacts.PHOTO_ID},
                    Contacts.STARRED + "=1", null, Contacts.SORT_KEY_PRIMARY)) {
                while (cursor != null && cursor.moveToNext() && strip.getChildCount() < 8) {
                    add(strip, cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                            cursor.getLong(3));
                }
            }
        }
        mView.findViewById(R.id.people_favorites_section)
                .setVisibility(strip.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    private void add(ViewGroup strip, long id, String key, String name, long photoId) {
        final View item = LayoutInflater.from(mActivity)
                .inflate(R.layout.people_favorite, strip, false);
        final ImageView photo = item.findViewById(R.id.favorite_photo);
        ((TextView) item.findViewById(R.id.favorite_name)).setText(name);
        ExpressiveShapes.clip(photo, id);
        ContactPhotoManager.getInstance(mActivity).loadThumbnail(photo, photoId, false, false,
                new DefaultImageRequest(name, key, false));
        item.setOnClickListener(view -> ImplicitIntentsUtil.startQuickContact(
                mActivity, Contacts.getLookupUri(id, key), ScreenType.UNKNOWN));
        strip.addView(item);
    }
}
