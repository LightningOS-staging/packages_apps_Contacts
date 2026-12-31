/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.contacts.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

public class FlowLayout extends ViewGroup {

  private final int gap;

  public FlowLayout(Context context, AttributeSet attrs) {
    super(context, attrs);
    gap = Math.round(8 * getResources().getDisplayMetrics().density);
  }

  @Override
  protected void onMeasure(int widthSpec, int heightSpec) {
    int width = MeasureSpec.getSize(widthSpec);
    setMeasuredDimension(width, resolveSize(flow(width, false), heightSpec));
  }

  @Override
  protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
    flow(right - left, true);
  }

  private int flow(int width, boolean place) {
    int end = width - getPaddingRight();
    int x = getPaddingLeft();
    int y = getPaddingTop();
    int line = 0;
    boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    for (int i = 0; i < getChildCount(); i++) {
      View child = getChildAt(i);
      if (child.getVisibility() == GONE) {
        continue;
      }
      if (!place) {
        child.measure(
            MeasureSpec.makeMeasureSpec(
                Math.max(0, end - getPaddingLeft()), MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
      }
      int w = child.getMeasuredWidth();
      int h = child.getMeasuredHeight();
      if (x > getPaddingLeft() && x + w > end) {
        x = getPaddingLeft();
        y += line + gap;
        line = 0;
      }
      if (place) {
        int childLeft = rtl ? width - x - w : x;
        child.layout(childLeft, y, childLeft + w, y + h);
      }
      x += w + gap;
      line = Math.max(line, h);
    }
    return y + line + getPaddingBottom();
  }
}
