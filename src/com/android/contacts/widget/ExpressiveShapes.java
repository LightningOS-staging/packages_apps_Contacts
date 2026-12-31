/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.widget;

import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Path;
import android.view.View;
import android.view.ViewOutlineProvider;

import com.android.contacts.R;

public final class ExpressiveShapes {

  private static final int[] SHAPES = {
    R.string.expressive_path_cookie, R.string.expressive_path_clover,
    R.string.expressive_path_sunny
  };

  public static void clip(View view, long seed) {
    Path unit = parse(view.getContext().getString(SHAPES[(int) Math.floorMod(seed, 3L)]));
    view.setOutlineProvider(new ViewOutlineProvider() {
      @Override
      public void getOutline(View target, Outline outline) {
        Matrix matrix = new Matrix();
        matrix.setScale(target.getWidth() / 100f, target.getHeight() / 100f);
        Path path = new Path();
        unit.transform(matrix, path);
        outline.setPath(path);
      }
    });
    view.setClipToOutline(true);
    view.invalidateOutline();
  }

  private static Path parse(String data) {
    Path path = new Path();
    for (String token : data.split("(?=[MLZ])")) {
      if (token.startsWith("Z")) {
        path.close();
      } else if (!token.isEmpty()) {
        String[] point = token.substring(1).trim().split(" ");
        float x = Float.parseFloat(point[0]);
        float y = Float.parseFloat(point[1]);
        if (token.startsWith("M")) {
          path.moveTo(x, y);
        } else {
          path.lineTo(x, y);
        }
      }
    }
    return path;
  }

  private ExpressiveShapes() {}
}
