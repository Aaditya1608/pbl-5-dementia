
package com.example.cameraapp.dashboard.caregiver.fragments;

import android.os.Bundle;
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

    private CaregiverPatientsAdapter adapter;
    private ApiService apiService;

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

        adapter = new CaregiverPatientsAdapter();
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
}
