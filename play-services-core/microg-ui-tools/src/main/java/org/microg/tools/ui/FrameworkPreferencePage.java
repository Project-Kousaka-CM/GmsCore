// SPDX-License-Identifier: Apache-2.0
package org.microg.tools.ui;

import android.app.FragmentManager;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceGroup;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.UUID;

/**
 * A navigation destination backed by a platform PreferenceFragment. The navigation controller
 * owns the outer fragment. The Activity's platform FragmentManager owns the preference hierarchy,
 * list, dialog lifecycle and saved preference state. A tag keeps stacked pages independent.
 */
public abstract class FrameworkPreferencePage extends androidx.fragment.app.Fragment {
    private String tag;
    private PlatformList list;
    private FrameLayout container;
    private boolean initialized;
    private Bundle pendingHierarchy;
    private final HashMap<String, Preference> keyed = new HashMap<>();
    private final IdentityHashMap<Preference, PreferenceGroup> parents = new IdentityHashMap<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        pendingHierarchy = state == null ? null : state.getBundle("preferenceHierarchy");
        tag = state == null ? UUID.randomUUID().toString() : state.getString("platformListTag");
    }

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        container = new FrameLayout(inflater.getContext());
        return container;
    }

    @Override public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        FragmentManager manager = requireActivity().getFragmentManager();
        list = (PlatformList) manager.findFragmentByTag(tag);
        if (list == null) {
            list = new PlatformList();
            list.page = this;
            manager.beginTransaction().add(list, tag).commitAllowingStateLoss();
            manager.executePendingTransactions();
        } else {
            list.page = this;
        }
        initialize(state);
        attachList();
    }

    private void initialize(Bundle state) {
        if (initialized || list == null || list.getPreferenceManager() == null) return;
        initialized = true;
        onCreatePreferences(state, null);
        onBindPreferences();
        if (pendingHierarchy != null && list.getPreferenceScreen() != null) {
            list.getPreferenceScreen().restoreHierarchyState(pendingHierarchy);
            pendingHierarchy = null;
        }
    }

    private void attachList() {
        View content = list.getView();
        if (content != null && content.getParent() == null && container != null) container.addView(content);
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("platformListTag", tag);
        if (initialized && list.getPreferenceScreen() != null) {
            Bundle hierarchy = new Bundle();
            list.getPreferenceScreen().saveHierarchyState(hierarchy);
            state.putBundle("preferenceHierarchy", hierarchy);
        } else if (pendingHierarchy != null) {
            state.putBundle("preferenceHierarchy", pendingHierarchy);
        }
    }

    @Override public void onDestroyView() {
        if (list != null) {
            list.page = null;
            container.removeAllViews();
            if (!requireActivity().isChangingConfigurations() && !requireActivity().isFinishing()) {
                requireActivity().getFragmentManager().beginTransaction().remove(list).commitAllowingStateLoss();
            }
        }
        initialized = false;
        list = null;
        container = null;
        keyed.clear();
        parents.clear();
        super.onDestroyView();
    }

    public abstract void onCreatePreferences(Bundle state, String rootKey);
    protected void onBindPreferences() {}

    public final void addPreferencesFromResource(int resource) {
        list.setPreferenceScreen(null);
        list.addPreferencesFromResource(resource);
        index(list.getPreferenceScreen());
    }

    private void index(PreferenceGroup group) {
        for (int i = group.getPreferenceCount() - 1; i >= 0; i--) {
            Preference row = group.getPreference(i);
            parents.put(row, group);
            if (row.getKey() != null) keyed.put(row.getKey(), row);
            if (row instanceof PreferenceGroup) index((PreferenceGroup) row);
            if (row.getExtras().getBoolean("initiallyHidden", false)) group.removePreference(row);
        }
    }

    @SuppressWarnings("unchecked")
    public final <T extends Preference> T findPreference(CharSequence key) {
        Preference current = list.findPreference(key);
        return (T) (current != null ? current : keyed.get(key.toString()));
    }

    protected final boolean rowVisible(Preference row) {
        PreferenceGroup group = parents.get(row);
        if (group == null) return true;
        for (int i = 0; i < group.getPreferenceCount(); i++) if (group.getPreference(i) == row) return true;
        return false;
    }

    protected final void setRowVisible(Preference row, boolean visible) {
        PreferenceGroup group = parents.get(row);
        if (group == null || visible == rowVisible(row)) return;
        if (visible) group.addPreference(row);
        else group.removePreference(row);
    }

    public static final class PlatformList extends PreferenceFragment {
        private FrameworkPreferencePage page;

        @Override public void onCreate(Bundle state) {
            super.onCreate(state);
            if (page != null) page.initialize(state);
        }

        @Override public void onActivityCreated(Bundle state) {
            super.onActivityCreated(null);
        }

        @Override public void onViewCreated(View view, Bundle state) {
            super.onViewCreated(view, state);
            if (page != null) page.attachList();
        }
    }
}
