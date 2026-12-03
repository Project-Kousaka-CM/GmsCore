package org.microg.gms.ui

import android.content.Intent
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.gms.R

/** Return legacy and deep-link entry points to the platform dashboard. */
class SettingsFragment : Fragment() {
    override fun onResume() {
        super.onResume()
        if (findNavController().currentDestination?.id == R.id.settingsFragment) {
            startActivity(Intent(requireContext(), HoloDashboardActivity::class.java))
            requireActivity().finish()
        }
    }
}
