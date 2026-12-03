package org.microg.gms.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.BuildConfig;
import com.google.android.gms.R;

import org.microg.gms.common.Constants;
import org.microg.gms.ui.settings.SettingsProvider;

import static org.microg.gms.ui.UtilsKt.buildAlertDialog;
import static org.microg.gms.ui.settings.SettingsProviderKt.getAllSettingsProviders;

public class MainSettingsActivity extends FragmentActivity
        implements PreferenceFragmentCompat.OnPreferenceDisplayDialogCallback {

    private static final String FIRST_RUN_MASTER = "org.microg.gms_firstRun";
    private static final String FIRST_RUN_PREF = "as_run";

    private NavController getNavController() {
        return ((NavHostFragment)getSupportFragmentManager().findFragmentById(R.id.navhost)).getNavController();
    }

    private void showDialogIfNeeded() {
        SharedPreferences prefs = getSharedPreferences(FIRST_RUN_MASTER, MODE_PRIVATE);
        if (Constants.USER_MICROG_PACKAGE_NAME.equals(BuildConfig.APPLICATION_ID) &&
                prefs.getBoolean(FIRST_RUN_PREF, true)) {
            buildAlertDialog(this)
                    .setMessage(R.string.limited_services_dialog_information)
                    .setTitle(R.string.limited_services_app_name)
                    .setPositiveButton(R.string.limited_services_dialog_information_ack, (dialog, id) -> {
                        prefs.edit().putBoolean(FIRST_RUN_PREF, false).apply();
                    })
                    .create()
                    .show();
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // Keep support-library attributes for the existing settings fragments.
        // Platform widgets and window decor use the running ROM's Holo resources.
        getTheme().applyStyle(android.R.style.Theme_Holo, true);
        getTheme().applyStyle(R.style.HoloSettingsOverlay, true);
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        for (SettingsProvider settingsProvider : getAllSettingsProviders(this)) {
            settingsProvider.preProcessSettingsIntent(intent);
        }

        setContentView(R.layout.settings_root_activity);

        for (SettingsProvider settingsProvider : getAllSettingsProviders(this)) {
            settingsProvider.extendNavigation(getNavController());
        }

        getNavController().addOnDestinationChangedListener((controller, destination, arguments) -> {
            setTitle(destination.getLabel());
            getActionBar().setDisplayHomeAsUpEnabled(controller.getPreviousBackStackEntry() != null);
        });
        showDialogIfNeeded();
    }

    @Override
    public boolean onPreferenceDisplayDialog(PreferenceFragmentCompat caller, Preference preference) {
        if (preference.getClass() != ListPreference.class) return false;
        HoloListDialog dialog = new HoloListDialog();
        Bundle args = new Bundle();
        args.putString("key", preference.getKey());
        dialog.setArguments(args);
        dialog.setTargetFragment(caller, 0);
        dialog.show(caller.getParentFragmentManager(), "holo_list");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home && getNavController().navigateUp()) return true;
        return super.onOptionsItemSelected(item);
    }
}
