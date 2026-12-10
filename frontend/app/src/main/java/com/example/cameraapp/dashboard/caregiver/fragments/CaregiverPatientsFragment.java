
package com.example.cameraapp.dashboard.caregiver.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.caregiver.adapters.CaregiverPatientsAdapter;
import com.example.cameraapp.dashboard.caregiver.analytics.activities.PatientAnalyticsActivity;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.caregiver.CaregiverPatientResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CaregiverPatientsFragment extends Fragment {

    private RecyclerView rvPatients;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    private static final long CLICK_DEBOUNCE_MS = 500L;

    private CaregiverPatientsAdapter adapter;
    private ApiService apiService;
    private long lastPatientClickMs = 0L;

    public CaregiverPatientsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_caregiver_patients,
                container,
                false
        );

        rvPatients = view.findViewById(R.id.rv_patients);
        progressBar = view.findViewById(R.id.progress_bar);
        tvEmpty = view.findViewById(R.id.tv_empty);

        rvPatients.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new CaregiverPatientsAdapter(this::openPatientAnalytics);
        rvPatients.setAdapter(adapter);

        apiService = RetrofitClient.getApiService(requireContext());

        fetchPatients();

        return view;
    }

    private void fetchPatients() {

        progressBar.setVisibility(View.VISIBLE);
        rvPatients.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);

        apiService.getCaregiverPatients().enqueue(new Callback<List<CaregiverPatientResponse>>() {

            @Override
            public void onResponse(
                    @NonNull Call<List<CaregiverPatientResponse>> call,
                    @NonNull Response<List<CaregiverPatientResponse>> response) {

                if (!isAdded()) return;

                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {

                    List<CaregiverPatientResponse> patients = response.body();

                    if (patients.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        rvPatients.setVisibility(View.GONE);
                    } else {
                        adapter.setPatients(patients);
                        rvPatients.setVisibility(View.VISIBLE);
                        tvEmpty.setVisibility(View.GONE);
                    }

                } else {
                    Toast.makeText(
                            requireContext(),
                            "Unable to load patients",
                            Toast.LENGTH_SHORT
                    ).show();

                    tvEmpty.setText("Failed to load patients. Please try again.");
                    tvEmpty.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<List<CaregiverPatientResponse>> call,
                    @NonNull Throwable t) {

                if (!isAdded()) return;

                progressBar.setVisibility(View.GONE);

                tvEmpty.setText("Network error. Please check your connection.");
                tvEmpty.setVisibility(View.VISIBLE);

                Toast.makeText(
                        requireContext(),
                        t.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void openPatientAnalytics(CaregiverPatientResponse patient) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastPatientClickMs < CLICK_DEBOUNCE_MS) {
            return;
        }
        lastPatientClickMs = now;

        if (patient == null || patient.getId() == null || patient.getId().trim().isEmpty()) {
            Toast.makeText(requireContext(), "Patient ID unavailable.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(requireContext(), PatientAnalyticsActivity.class);
        intent.putExtra(PatientAnalyticsActivity.EXTRA_PATIENT_ID, patient.getId());
        intent.putExtra(PatientAnalyticsActivity.EXTRA_PATIENT_NAME, patient.getFull_name());
        intent.putExtra(PatientAnalyticsActivity.EXTRA_PATIENT_EMAIL, patient.getEmail());
        intent.putExtra(PatientAnalyticsActivity.EXTRA_PATIENT_DOB, patient.getDob());
        startActivity(intent);
    }
}
