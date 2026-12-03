// SPDX-License-Identifier: Apache-2.0
package org.microg.gms.ui;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;

import androidx.fragment.app.DialogFragment;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceFragmentCompat;

/** The settings fragment owns the preference and validates each selection. */
public final class HoloListDialog extends DialogFragment {
    @Override
    public Dialog onCreateDialog(Bundle state) {
        PreferenceFragmentCompat owner = (PreferenceFragmentCompat) getTargetFragment();
        ListPreference pref = owner.findPreference(requireArguments().getString("key"));
        return new AlertDialog.Builder(requireActivity(), AlertDialog.THEME_HOLO_DARK)
                .setTitle(pref.getDialogTitle())
                .setSingleChoiceItems(pref.getEntries(), pref.findIndexOfValue(pref.getValue()),
                        (dialog, index) -> {
                            String value = pref.getEntryValues()[index].toString();
                            if (pref.callChangeListener(value)) pref.setValue(value);
                            dismiss();
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
    }
}
