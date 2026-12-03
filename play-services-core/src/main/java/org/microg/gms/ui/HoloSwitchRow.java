package org.microg.gms.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

/** Use the platform preference row with the widget ID expected by SwitchPreferenceCompat. */
public final class HoloSwitchRow extends FrameLayout {
    public HoloSwitchRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedArray row = context.obtainStyledAttributes(null, new int[]{android.R.attr.layout},
                android.R.attr.preferenceStyle, 0);
        try {
            LayoutInflater.from(context).inflate(row.getResourceId(0, 0), this, true);
        } finally {
            row.recycle();
        }
    }
}
