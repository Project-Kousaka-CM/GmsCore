/*
 * SPDX-FileCopyrightText: 2020, microG Project Team
 * SPDX-License-Identifier: Apache-2.0
 */

package org.microg.gms.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.TextView
import android.preference.Preference

class TextPreference : Preference {
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context) : super(context)


    override fun onBindView(holder: android.view.View) {
        super.onBindView(holder)
        val textView = holder.findViewById<TextView>(android.R.id.summary)
        textView?.maxLines = Int.MAX_VALUE
    }
}
