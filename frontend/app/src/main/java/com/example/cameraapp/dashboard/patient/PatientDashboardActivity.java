package com.example.cameraapp.dashboard.patient;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.fragments.GameHistoryFragment;
import com.example.cameraapp.dashboard.patient.fragments.GamesFragment;
import com.example.cameraapp.dashboard.patient.fragments.ProfileFragment;
import com.example.cameraapp.dashboard.patient.fragments.RequestsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class PatientDashboardActivity extends AppCompatActivity {

    public static final String EXTRA_SELECTED_TAB = "extra_selected_tab";

    BottomNavigationView bottomNavigation;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_patient_dashboard);

        bottomNavigation = findViewById(R.id.bottom_navigation);

        if(savedInstanceState == null){
            int initialTab = getIntent().getIntExtra(EXTRA_SELECTED_TAB, R.id.nav_games);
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
        if (intent != null && intent.hasExtra(EXTRA_SELECTED_TAB) && bottomNavigation != null) {
            int tabId = intent.getIntExtra(EXTRA_SELECTED_TAB, R.id.nav_games);
            if (bottomNavigation.getSelectedItemId() != tabId) {
                bottomNavigation.setSelectedItemId(tabId);
            } else {
                loadFragmentForTab(tabId);
            }
        }
    }

    private Fragment fragmentForTab(int id) {
        if (id == R.id.nav_profile) {
            return new ProfileFragment();
        } else if (id == R.id.nav_games) {
            return new GamesFragment();
        } else if (id == R.id.nav_requests) {
            return new RequestsFragment();
        } else if (id == R.id.nav_history) {
            return new GameHistoryFragment();
        }
        return null;
    }

    private void loadFragmentForTab(int id) {
        Fragment fragment = fragmentForTab(id);
        if (fragment != null) {
            loadFragment(fragment);
        } else {
            loadFragment(new GamesFragment());
        }
    }

    private void loadFragment(Fragment fragment) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}