/*
 * SPDX-FileCopyrightText: 2022 microG Project Team
 * SPDX-License-Identifier: Apache-2.0
 */

package org.microg.gms.droidguard.core.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.preference.EditTextPreference
import android.preference.CheckBoxPreference
import org.microg.gms.ui.NativePreferencePage
import android.preference.TwoStatePreference
import org.microg.gms.droidguard.core.DroidGuardPreferences
import org.microg.gms.droidguard.core.DroidGuardPreferences.Mode.Embedded
import org.microg.gms.droidguard.core.DroidGuardPreferences.Mode.Network
import org.microg.gms.droidguard.core.R

class DroidGuardPreferencesFragment : NativePreferencePage() {
    private lateinit var modeEmbedded: CheckBoxPreference
    private lateinit var modeNetwork: CheckBoxPreference
    private lateinit var server: EditTextPreference
    private lateinit var blockHardwareAttestation: TwoStatePreference

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_droidguard)
    }

    @SuppressLint("RestrictedApi")
    override fun onBindPreferences() {
        modeEmbedded = findPreference("pref_droidguard_mode_embedded") ?: modeEmbedded
        modeNetwork = findPreference("pref_droidguard_mode_network") ?: modeNetwork
        server = findPreference<EditTextPreference>("pref_droidguard_server")
        server.editText.hint = "https://example.com/droidguard/"
        blockHardwareAttestation = findPreference("pref_droidguard_block_hw_attestation") ?: blockHardwareAttestation
        modeEmbedded.setOnPreferenceChangeListener { row, _ ->
            DroidGuardPreferences.setMode(row.context, Embedded)
            updateConfiguration()
            false
        }
        modeNetwork.setOnPreferenceChangeListener { row, _ ->
            DroidGuardPreferences.setMode(row.context, Network)
            updateConfiguration()
            false
        }
        server.setOnPreferenceChangeListener { _, value ->
            DroidGuardPreferences.setNetworkServerUrl(requireContext(), value as String)
            server.summary = value
            true
        }
        blockHardwareAttestation.setOnPreferenceChangeListener { _, newValue ->
            DroidGuardPreferences.setHardwareAttestationBlocked(requireContext(), newValue as Boolean)
            true
        }
        modeEmbedded.isEnabled = !DroidGuardPreferences.isForcedLocalDisabled(requireContext())
        blockHardwareAttestation.isChecked = DroidGuardPreferences.isHardwareAttestationBlocked(requireContext())
        updateConfiguration()
    }

    fun updateConfiguration() {
        val mode = DroidGuardPreferences.getMode(requireContext())
        modeEmbedded.isChecked = mode == Embedded
        modeNetwork.isChecked = mode == Network
        server.text = DroidGuardPreferences.getNetworkServerUrl(requireContext()) ?: ""
        server.summary = server.text
        server.isEnabled = mode == Network
        blockHardwareAttestation.isEnabled = mode == Embedded
    }
}
