// SPDX-License-Identifier: Apache-2.0
package org.microg.gms.ui

import android.preference.Preference
import org.microg.tools.ui.FrameworkPreferencePage

abstract class NativePreferencePage : FrameworkPreferencePage() {
    protected var Preference.isVisible: Boolean
        get() = rowVisible(this)
        set(value) = setRowVisible(this, value)
}
