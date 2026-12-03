/*
 * SPDX-FileCopyrightText: 2020, microG Project Team
 * SPDX-License-Identifier: Apache-2.0
 */

package org.microg.gms.ui

import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.gms.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.microg.gms.checkin.CheckinPreferences
import org.microg.gms.gcm.GcmDatabase
import org.microg.gms.gcm.GcmPrefs
import org.microg.gms.safetynet.SafetyNetPreferences
import org.microg.gms.ui.settings.SettingsProvider.Companion.Entry
import org.microg.gms.ui.settings.SettingsProvider.Companion.Group
import org.microg.gms.ui.settings.getAllSettingsProviders

class SettingsFragment : Fragment() {
    private data class Row(val title: String, val destination: Int = 0, val icon: Drawable? = null, val summary: String? = null)

    private var refresh: Job? = null
    private var entries = emptyList<Entry>()
    private var summaries = emptyMap<Int, String>()
    private var rows = emptyList<Row>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val context = inflater.context
        // These are the running ICS framework layouts used by PreferenceActivity and CM9 Settings.
        val root = inflater.inflate(resources.getIdentifier("preference_list_content_single", "layout", "android"), container, false)
        val list = root.findViewById<ListView>(android.R.id.list)
        entries = getAllSettingsProviders(context).flatMap { it.getEntriesStatic(context) }
        rows = dashboardRows()
        list.adapter = HeaderAdapter(inflater)
        list.setOnItemClickListener { _, _, position, _ ->
            findNavController().navigate(context, rows[position].destination)
        }
        return root
    }

    private fun dashboardRows(): List<Row> = buildList {
        fun row(title: Int, destination: Int, icon: Int, summary: String? = summaries[destination]) {
            add(Row(getString(title), destination, AppCompatResources.getDrawable(requireContext(), icon), summary))
        }
        fun providerRows(group: Group) {
            entries.filter { it.group == group }.forEach { add(Row(it.title, it.navigationId, it.icon, it.summary)) }
        }
        row(org.microg.tools.ui.R.string.self_check_title, R.id.openSelfcheck, R.drawable.ic_check_list, getString(org.microg.tools.ui.R.string.self_check_desc))
        providerRows(Group.HEADER)
        add(Row(getString(R.string.prefcat_google_services)))
        row(R.string.pref_accounts_title, R.id.accountManagerFragment, R.drawable.ic_manage_accounts, getString(R.string.pref_accounts_summary))
        row(R.string.service_name_checkin, R.id.openCheckinSettings, R.drawable.ic_device_login)
        row(R.string.service_name_mcs, R.id.openGcmSettings, R.drawable.ic_cloud_bell)
        row(R.string.service_name_device_attestation, R.id.openSafetyNetSettings, R.drawable.ic_certificate)
        row(R.string.service_name_vending, R.id.openVendingSettings, R.drawable.ic_shop)
        row(R.string.service_name_work_profile, R.id.openWorkProfileSettings, R.drawable.ic_work)
        providerRows(Group.GOOGLE)
        row(org.microg.gms.location.core.R.string.service_name_location, R.id.openLocationSettings, R.drawable.ic_map_marker)
        providerRows(Group.OTHER)
        row(R.string.pref_about_title, R.id.openAbout, org.microg.gms.base.core.R.drawable.ic_info_outline,
            getString(org.microg.tools.ui.R.string.about_version_str, AboutFragment.getSelfVersion(requireContext())))
        providerRows(Group.FOOTER)
    }

    private inner class HeaderAdapter(private val inflater: LayoutInflater) : BaseAdapter() {
        private val layout = resources.getIdentifier("preference_header_item", "layout", "android")
        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getViewTypeCount() = 2
        override fun getItemViewType(position: Int) = if (isEnabled(position)) 1 else 0
        override fun areAllItemsEnabled() = false
        override fun isEnabled(position: Int) = rows[position].destination != 0

        override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
            val row = getItem(position)
            if (!isEnabled(position)) {
                val label = recycled as? TextView ?: TextView(inflater.context, null, android.R.attr.listSeparatorTextViewStyle)
                label.text = row.title
                return label
            }
            val view = recycled ?: inflater.inflate(layout, parent, false)
            view.findViewById<TextView>(android.R.id.title).text = row.title
            view.findViewById<TextView>(android.R.id.summary).apply {
                text = row.summary
                visibility = if (row.summary.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            view.findViewById<ImageView>(android.R.id.icon).apply {
                setImageDrawable(row.icon)
                setColorFilter(0xffeeeeee.toInt(), PorterDuff.Mode.SRC_IN)
            }
            return view
        }
    }

    override fun onResume() {
        super.onResume()
        val context = requireContext().applicationContext
        refresh = viewLifecycleOwner.lifecycleScope.launch {
            summaries = withContext(Dispatchers.IO) {
                val enabled = org.microg.gms.base.core.R.string.service_status_enabled_short
                val disabled = org.microg.gms.base.core.R.string.service_status_disabled_short
                val push = if (GcmPrefs.get(context).isEnabled) {
                    val database = GcmDatabase(context)
                    val count = try { database.registrationList.size } finally { database.close() }
                    context.getString(enabled) + " - " +
                        context.resources.getQuantityString(R.plurals.gcm_registered_apps_counter, count, count)
                } else context.getString(disabled)
                mapOf(
                    R.id.openGcmSettings to push,
                    R.id.openCheckinSettings to context.getString(if (CheckinPreferences.isEnabled(context)) enabled else disabled),
                    R.id.openSafetyNetSettings to context.getString(if (SafetyNetPreferences.isEnabled(context)) enabled else disabled)
                )
            }
            entries = getAllSettingsProviders(context).flatMap { it.getEntriesDynamic(context) }
            rows = dashboardRows()
            (requireView().findViewById<ListView>(android.R.id.list).adapter as HeaderAdapter).notifyDataSetChanged()
        }
    }

    override fun onPause() {
        refresh?.cancel()
        super.onPause()
    }
}
