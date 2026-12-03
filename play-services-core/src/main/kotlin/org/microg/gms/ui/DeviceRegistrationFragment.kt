/*
 * SPDX-FileCopyrightText: 2020, microG Project Team
 * SPDX-License-Identifier: Apache-2.0
 */

package org.microg.gms.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.preference.ListPreference
import android.preference.Preference
import android.preference.PreferenceCategory
import android.preference.PreferenceFragment
import android.preference.SwitchPreference
import android.text.format.DateUtils
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.google.android.gms.R
import org.microg.gms.checkin.CheckinPreferences
import org.microg.gms.checkin.getCheckinServiceInfo
import org.microg.gms.profile.ProfileManager
import org.microg.gms.profile.ProfileManager.PROFILE_AUTO
import org.microg.gms.profile.ProfileManager.PROFILE_NATIVE
import org.microg.gms.profile.ProfileManager.PROFILE_REAL
import org.microg.gms.profile.ProfileManager.PROFILE_SYSTEM
import org.microg.gms.profile.ProfileManager.PROFILE_USER
import java.io.File
import java.io.FileOutputStream

class DeviceRegistrationActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        actionBar?.setDisplayHomeAsUpEnabled(true)
        if (state == null) fragmentManager.beginTransaction()
            .add(android.R.id.content, DeviceRegistrationFragment()).commit()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != android.R.id.home) return super.onOptionsItemSelected(item)
        finish()
        return true
    }
}

class DeviceRegistrationFragment : PreferenceFragment() {
    private lateinit var toggle: SwitchPreference
    private lateinit var deviceProfile: ListPreference
    private lateinit var profileGroup: PreferenceCategory
    private lateinit var serial: Preference
    private lateinit var status: Preference
    private lateinit var androidId: Preference
    private var refresh: Job? = null

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == IMPORT_PROFILE && resultCode == Activity.RESULT_OK) onFileSelected(data?.data)
    }

    private fun onFileSelected(uri: Uri?) {
        if (uri == null) return
        try {
            val context = activity
            val file = File.createTempFile("profile_", ".xml", context.cacheDir)
            try {
                val input = context.contentResolver.openInputStream(uri) ?: return
                input.use { inputStream ->
                    FileOutputStream(file).use { inputStream.copyTo(it) }
                }
                val success = ProfileManager.importUserProfile(context, file)
                if (success && ProfileManager.isAutoProfile(context, PROFILE_USER)) {
                    ProfileManager.setProfile(context, PROFILE_USER)
                }
            } finally {
                file.delete()
            }
            refreshProfile()
        } catch (e: Exception) {
            Log.w(TAG, e)
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        addPreferencesFromResource(R.xml.preferences_device_registration)
        toggle = findPreference("pref_checkin_enabled") as SwitchPreference
        deviceProfile = findPreference("pref_device_profile") as ListPreference
        profileGroup = findPreference("prefcat_device_profile") as PreferenceCategory
        serial = findPreference("pref_device_serial")
        status = findPreference("pref_device_registration_status")
        androidId = findPreference("pref_device_registration_android_id")

        deviceProfile.setOnPreferenceChangeListener { _, value ->
            ProfileManager.setProfile(activity, value as String)
            refreshProfile()
            true
        }
        findPreference("pref_device_profile_import").setOnPreferenceClickListener {
            val picker = Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/xml")
            try {
                startActivityForResult(picker, IMPORT_PROFILE)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(activity, R.string.checkin_no_profile_picker, Toast.LENGTH_SHORT).show()
            }
            true
        }
        toggle.setOnPreferenceChangeListener { _, value ->
            CheckinPreferences.setEnabled(activity, value as Boolean)
            refreshStatus()
            true
        }
    }

    private fun refreshProfile() {
        val context = activity
        serial.summary = ProfileManager.getSerial(context)
        val configuredProfile = ProfileManager.getConfiguredProfile(context)
        val autoProfile = ProfileManager.getAutoProfile(context)
        val autoProfileName = when (autoProfile) {
            PROFILE_NATIVE -> getString(R.string.profile_name_native)
            PROFILE_REAL -> getString(R.string.profile_name_real)
            else -> ProfileManager.getProfileName(context, autoProfile)
        }
        val profiles =
            mutableListOf(PROFILE_AUTO, PROFILE_NATIVE, PROFILE_REAL)
        val profileNames = mutableListOf(getString(R.string.profile_name_auto, autoProfileName), getString(R.string.profile_name_native), getString(R.string.profile_name_real))
        if (ProfileManager.hasProfile(context, PROFILE_SYSTEM)) {
            profiles.add(PROFILE_SYSTEM)
            profileNames.add(getString(R.string.profile_name_system, ProfileManager.getProfileName(context, PROFILE_SYSTEM)))
        }
        if (ProfileManager.hasProfile(context, PROFILE_USER)) {
            profiles.add(PROFILE_USER)
            profileNames.add(getString(R.string.profile_name_user, ProfileManager.getProfileName(context, PROFILE_USER)))
        }
        for (profile in R.xml::class.java.declaredFields.map { it.name }
            .filter { it.startsWith("profile_") }
            .map { it.substring(8) }
            .sorted()) {
            val profileName = ProfileManager.getProfileName(context, profile)
            if (profileName != null) {
                profiles.add(profile)
                profileNames.add(profileName)
            }
        }
        deviceProfile.entryValues = profiles.toTypedArray()
        deviceProfile.entries = profileNames.toTypedArray()
        deviceProfile.value = configuredProfile
        deviceProfile.summary =
            profiles.indexOf(configuredProfile).takeIf { it >= 0 }?.let { profileNames[it] } ?: "Unknown"
    }

    override fun onResume() {
        super.onResume()

        toggle.isChecked = CheckinPreferences.isEnabled(activity)
        refreshProfile()
        refreshStatus()
    }

    override fun onPause() {
        refresh?.cancel()
        super.onPause()
    }

    private fun setVisible(row: Preference, visible: Boolean) {
        val present = profileGroup.findPreference(row.key) != null
        if (visible && !present) profileGroup.addPreference(row)
        if (!visible && present) profileGroup.removePreference(row)
    }

    private fun refreshStatus() {
        refresh?.cancel()
        val context = activity.applicationContext
        refresh = CoroutineScope(Dispatchers.Main).launch {
            while (true) {
                val info = getCheckinServiceInfo(context)
                setVisible(status, info.configuration.enabled)
                val registered = info.lastCheckin > 0
                setVisible(androidId, info.configuration.enabled && registered)
                status.summary = if (registered) getString(R.string.checkin_last_registration,
                    DateUtils.getRelativeTimeSpanString(info.lastCheckin, System.currentTimeMillis(), 0))
                else getString(R.string.checkin_not_registered)
                if (registered) androidId.summary = info.androidId.toString(16)
                delay(UPDATE_INTERVAL)
            }
        }
    }

    companion object {
        private const val IMPORT_PROFILE = 1
        private const val UPDATE_INTERVAL = 1000L
    }
}
