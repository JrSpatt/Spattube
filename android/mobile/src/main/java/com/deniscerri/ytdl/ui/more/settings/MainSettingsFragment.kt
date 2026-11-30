package com.deniscerri.ytdl.ui.more.settings

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.deniscerri.ytdl.R

class MainSettingsFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.root_preferences, rootKey)
        mapOf(
            "appearance" to R.id.appearanceSettingsFragment,
            "folders" to R.id.folderSettingsFragment,
            "downloading" to R.id.downloadSettingsFragment,
            "processing" to R.id.processingSettingsFragment,
            "updating" to R.id.updateSettingsFragment,
            "advanced" to R.id.advancedSettingsFragment
        ).forEach { (key, destination) ->
            findPreference<Preference>(key)?.setOnPreferenceClickListener {
                findNavController().navigate(destination)
                true
            }
        }
    }
}
