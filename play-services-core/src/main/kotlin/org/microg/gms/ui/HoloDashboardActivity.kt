/*
 * SPDX-License-Identifier: Apache-2.0
 */
package org.microg.gms.ui

import android.app.Activity
import android.content.Intent
import android.graphics.PorterDuff
import android.os.Bundle
import android.preference.Preference
import android.preference.PreferenceCategory
import android.preference.PreferenceFragment
import com.google.android.gms.R
import kotlinx.coroutines.*
import org.microg.gms.checkin.CheckinPreferences
import org.microg.gms.gcm.GcmDatabase
import org.microg.gms.gcm.GcmPrefs
import org.microg.gms.safetynet.SafetyNetPreferences
import org.microg.gms.ui.settings.SettingsProvider.Companion.Entry
import org.microg.gms.ui.settings.SettingsProvider.Companion.Group
import org.microg.gms.ui.settings.getAllSettingsProviders

class HoloDashboardActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (state == null) fragmentManager.beginTransaction()
            .add(android.R.id.content, DashboardPreferences()).commit()
        MainSettingsActivity.showDialogIfNeeded(this)
    }
}

class DashboardPreferences : PreferenceFragment() {
    private var refresh: Job? = null
    private val providerRows = mutableListOf<Pair<android.preference.PreferenceGroup, Preference>>()
    private val destinations = mapOf(
        "pref_self_check" to R.id.selfcheckFragment, "pref_accounts" to R.id.accountManagerFragment,
        "pref_checkin" to R.id.checkinFragment, "pref_gcm" to R.id.gcmFragment,
        "pref_snet" to R.id.safetyNetFragment, "pref_vending" to R.id.vendingFragment,
        "pref_work_profile" to R.id.workProfileFragment, "pref_location" to R.id.nav_location,
        "pref_about" to R.id.aboutFragment
    )

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        addPreferencesFromResource(R.xml.preferences_start)
        for ((key, destination) in destinations) bind(findPreference(key), destination)
        findPreference("pref_about").summary = getString(org.microg.tools.ui.R.string.about_version_str,
            AboutFragment.getSelfVersion(activity))
        renderProviders(getAllSettingsProviders(activity).flatMap { it.getEntriesStatic(activity) })
    }

    private fun bind(row: Preference, destination: Int) {
        row.setOnPreferenceClickListener {
            val detail = if (destination == R.id.checkinFragment) Intent(activity, DeviceRegistrationActivity::class.java)
            else Intent(activity, DashboardDetailActivity::class.java).putExtra("destination", destination)
            startActivity(detail)
            true
        }
    }

    private fun renderProviders(entries: List<Entry>) {
        for ((group, row) in providerRows) group.removePreference(row)
        providerRows.clear()
        for (entry in entries) {
            val group = if (entry.group == Group.GOOGLE) findPreference("prefcat_google_services") as PreferenceCategory else preferenceScreen
            val row = Preference(activity).apply {
                key = entry.key
                title = entry.title
                summary = entry.summary
                icon = entry.icon?.mutate()?.apply { setColorFilter(0xffeeeeee.toInt(), PorterDuff.Mode.SRC_IN) }
                order = when (entry.group) {
                    Group.HEADER -> 1
                    Group.GOOGLE -> Int.MAX_VALUE
                    Group.OTHER -> 201
                    Group.FOOTER -> 301
                }
            }
            bind(row, entry.navigationId)
            group.addPreference(row)
            providerRows.add(group to row)
        }
    }

    override fun onResume() {
        super.onResume()
        val context = activity.applicationContext
        refresh = CoroutineScope(Dispatchers.Main).launch {
            val summaries = withContext(Dispatchers.IO) {
                val on = org.microg.gms.base.core.R.string.service_status_enabled_short
                val off = org.microg.gms.base.core.R.string.service_status_disabled_short
                val push = if (GcmPrefs.get(context).isEnabled) {
                    val database = GcmDatabase(context)
                    val count = try { database.registrationList.size } finally { database.close() }
                    context.getString(on) + " - " + context.resources.getQuantityString(R.plurals.gcm_registered_apps_counter, count, count)
                } else context.getString(off)
                mapOf("pref_gcm" to push,
                    "pref_checkin" to context.getString(if (CheckinPreferences.isEnabled(context)) on else off),
                    "pref_snet" to context.getString(if (SafetyNetPreferences.isEnabled(context)) on else off))
            }
            for ((key, text) in summaries) findPreference(key).summary = text
            renderProviders(getAllSettingsProviders(context).flatMap { it.getEntriesDynamic(context) })
        }
    }

    override fun onPause() {
        refresh?.cancel()
        super.onPause()
    }
}
