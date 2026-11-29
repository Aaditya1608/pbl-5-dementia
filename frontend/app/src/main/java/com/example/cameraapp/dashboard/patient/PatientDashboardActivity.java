package com.example.cameraapp.dashboard.patient;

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
    BottomNavigationView bottomNavigation;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_patient_dashboard);

        bottomNavigation = findViewById(R.id.bottom_navigation);

        if(savedInstanceState == null){
            bottomNavigation.setSelectedItemId(R.id.nav_games);
            loadFragment(new GamesFragment());
        }
        bottomNavigation.setOnItemSelectedListener(item -> {

            Fragment fragment = null;

            int id = item.getItemId();

            if (id == R.id.nav_profile) {
                fragment = new ProfileFragment();
            }
            else if (id == R.id.nav_games) {
                fragment = new GamesFragment();
            }
            else if (id == R.id.nav_requests) {
                fragment = new RequestsFragment();
            }
            else if (id == R.id.nav_history) {
                fragment = new GameHistoryFragment();
            }

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }

            return false;
        });

    }
    private void loadFragment(Fragment fragment) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}