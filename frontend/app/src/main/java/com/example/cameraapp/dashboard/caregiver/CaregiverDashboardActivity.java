
package com.example.cameraapp.dashboard.caregiver;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.caregiver.fragments.CaregiverPatientsFragment;
import com.example.cameraapp.dashboard.caregiver.fragments.CaregiverRequestsFragment;
import com.example.cameraapp.dashboard.caregiver.fragments.CaregiverSettingsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class CaregiverDashboardActivity extends AppCompatActivity {

    public static final String EXTRA_SELECTED_TAB = "extra_selected_tab";

    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_caregiver_dashboard);

        bottomNavigation = findViewById(R.id.caregiver_bottom_navigation);

        if (savedInstanceState == null) {
            int initialTab = getIntent().getIntExtra(
                    EXTRA_SELECTED_TAB,
                    R.id.nav_patients
            );

            bottomNavigation.setSelectedItemId(initialTab);
            loadFragmentForTab(initialTab);
        }

        bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment fragment = fragmentForTab(item.getItemId());

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }

            return false;
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);

        if (intent != null &&
                intent.hasExtra(EXTRA_SELECTED_TAB) &&
                bottomNavigation != null) {

            int tabId = intent.getIntExtra(
                    EXTRA_SELECTED_TAB,
                    R.id.nav_patients
            );

            if (bottomNavigation.getSelectedItemId() != tabId) {
                bottomNavigation.setSelectedItemId(tabId);
            } else {
                loadFragmentForTab(tabId);
            }
        }
    }

    private Fragment fragmentForTab(int id) {

        if (id == R.id.nav_patients) {
            return new CaregiverPatientsFragment();

        } else if (id == R.id.nav_requests) {
            return new CaregiverRequestsFragment();

        } else if (id == R.id.nav_settings) {
            return new CaregiverSettingsFragment();
        }

        return null;
    }

    private void loadFragmentForTab(int id) {
        Fragment fragment = fragmentForTab(id);

        if (fragment != null) {
            loadFragment(fragment);
        } else {
            loadFragment(new CaregiverPatientsFragment());
        }
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.caregiver_fragment_container, fragment)
                .commit();
    }
}
