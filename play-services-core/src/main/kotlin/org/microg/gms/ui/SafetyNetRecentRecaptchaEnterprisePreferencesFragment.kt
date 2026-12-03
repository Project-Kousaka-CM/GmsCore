package org.microg.gms.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.text.format.DateUtils
import android.preference.Preference
import com.google.android.gms.R
import org.microg.gms.safetynet.SafetyNetSummary


class SafetyNetRecentRecaptchaEnterprisePreferencesFragment : NativePreferencePage() {

    lateinit var snetSummary: SafetyNetSummary

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_snet_recent_recaptcha)
        snetSummary = arguments?.get("summary") as SafetyNetSummary
    }

    @SuppressLint("RestrictedApi")
    override fun onBindPreferences() {
        val requestType: Preference = findPreference("pref_request_type")!!
        val time : Preference = findPreference("pref_time")!!
        val status : Preference = findPreference("pref_status")!!
        val token : Preference = findPreference("pref_token")!!

        requestType.summary = "RECAPTCHA_ENTERPRISE"

        time.summary = DateUtils.getRelativeDateTimeString(context, snetSummary.timestamp, DateUtils.MINUTE_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, DateUtils.FORMAT_SHOW_TIME)


        val snetResponseStatus = snetSummary.responseStatus
        if (snetResponseStatus == null) {
            status.summary = getString(R.string.pref_safetynet_test_not_completed)
        } else {
            status.summary = snetResponseStatus.statusMessage
            token.summary = snetSummary.responseData
        }
    }

}