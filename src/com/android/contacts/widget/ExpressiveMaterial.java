/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.widget;

import android.app.Activity;
import android.view.Window;
import android.view.ViewGroup;
import android.view.Gravity;
import android.app.FragmentManager;
import android.app.Fragment;
import android.app.DialogFragment;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;

import com.android.contacts.R;

public final class ExpressiveMaterial implements Application.ActivityLifecycleCallbacks {

  public static final int SOLID = 0;
  public static final int FROSTED = 1;
  public static final int LIQUID = 2;

  private static final FragmentManager.FragmentLifecycleCallbacks SHEETS =
      new FragmentManager.FragmentLifecycleCallbacks() {
        @Override
        public void onFragmentStarted(FragmentManager manager, Fragment fragment) {
          if (fragment instanceof DialogFragment
              && ((DialogFragment) fragment).getDialog() instanceof AlertDialog) {
            Window window = ((DialogFragment) fragment).getDialog().getWindow();
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
          }
        }
      };

  public static int get(Context context) {
    int type;
    try {
      type = Settings.System.getInt(context.getContentResolver(), "lightning_ui_material", SOLID);
    } catch (RuntimeException e) {
      return SOLID;
    }
    return type == FROSTED || type == LIQUID ? type : SOLID;
  }

  public static void apply(Context context) {
    int type = get(context);
    context.getTheme().applyStyle(type == FROSTED ? R.style.ExpressiveMaterialFrosted
        : type == LIQUID ? R.style.ExpressiveMaterialLiquid
        : R.style.ExpressiveMaterialSolid, true);
  }

  public static int color(Context context, int attr) {
    TypedValue value = new TypedValue();
    context.getTheme().resolveAttribute(attr, value, true);
    return value.data;
  }

  @Override
  public void onActivityPreCreated(Activity activity, Bundle state) {
    apply(activity);
    activity.getFragmentManager().registerFragmentLifecycleCallbacks(SHEETS, true);
  }

  @Override
  public void onActivityCreated(Activity activity, Bundle state) {}

  @Override
  public void onActivityStarted(Activity activity) {}

  @Override
  public void onActivityResumed(Activity activity) {}

  @Override
  public void onActivityPaused(Activity activity) {}

  @Override
  public void onActivityStopped(Activity activity) {}

  @Override
  public void onActivitySaveInstanceState(Activity activity, Bundle state) {}

  @Override
  public void onActivityDestroyed(Activity activity) {}
}
