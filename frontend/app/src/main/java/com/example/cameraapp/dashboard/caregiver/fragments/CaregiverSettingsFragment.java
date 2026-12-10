
package com.example.cameraapp.dashboard.caregiver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import com.example.cameraapp.MainActivity;
import com.example.cameraapp.auth.LoginActivity;
import com.example.cameraapp.network.TokenManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cameraapp.R;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.caregiver.CaregiverProfileResponse;
import com.google.android.material.button.MaterialButton;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CaregiverSettingsFragment extends Fragment {

    private TextView tvCaregiverName;
    private TextView tvCaregiverEmail;
    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfilePhone;
    private MaterialButton btnLogout;

    private ApiService apiService;

    public CaregiverSettingsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_caregiver_settings,
                container,
                false
        );

        tvCaregiverName = view.findViewById(R.id.tv_caregiver_name);
        tvCaregiverEmail = view.findViewById(R.id.tv_caregiver_email);

        tvProfileName = view.findViewById(R.id.tv_profile_name);
        tvProfileEmail = view.findViewById(R.id.tv_profile_email);
        tvProfilePhone = view.findViewById(R.id.tv_profile_phone);
        btnLogout = view.findViewById(R.id.btn_logout);
        btnLogout.setOnClickListener(v -> logout());

        apiService = RetrofitClient.getApiService(requireContext());

        fetchCaregiverProfile();

        return view;
    }

    private void fetchCaregiverProfile() {

        apiService.getCaregiverProfile().enqueue(
                new Callback<CaregiverProfileResponse>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<CaregiverProfileResponse> call,
                            @NonNull Response<CaregiverProfileResponse> response) {

                        if (!isAdded()) return;

                        if (response.isSuccessful() && response.body() != null) {

                            CaregiverProfileResponse profile = response.body();

                            String name = profile.getFull_name();
                            String email = profile.getEmail();
                            String phone = profile.getPhone_number();

                            tvCaregiverName.setText(
                                    name != null ? name : "Caregiver"
                            );

                            tvCaregiverEmail.setText(
                                    email != null ? email : "Not available"
                            );

                            tvProfileName.setText(
                                    name != null ? name : "Not available"
                            );

                            tvProfileEmail.setText(
                                    email != null ? email : "Not available"
                            );

                            tvProfilePhone.setText(
                                    phone != null && !phone.isEmpty()
                                            ? phone
                                            : "Not available"
                            );

                        } else {

                            Toast.makeText(
                                    requireContext(),
                                    "Unable to load caregiver profile: "
                                            + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<CaregiverProfileResponse> call,
                            @NonNull Throwable t) {

                        if (!isAdded()) return;

                        Toast.makeText(
                                requireContext(),
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }
    private void logout() {

        btnLogout.setEnabled(false);

        apiService.logoutUser().enqueue(new Callback<ResponseBody>() {

            @Override
            public void onResponse(
                    @NonNull Call<ResponseBody> call,
                    @NonNull Response<ResponseBody> response) {

                if (!isAdded()) return;

                // Clear local authentication data
                TokenManager.clear(requireContext());

                navigateToLogin();
            }

            @Override
            public void onFailure(
                    @NonNull Call<ResponseBody> call,
                    @NonNull Throwable t) {

                if (!isAdded()) return;

                // Still clear the local session if the server is unreachable
                TokenManager.clear(requireContext());

                Toast.makeText(
                        requireContext(),
                        "Could not contact logout server. Logged out locally.",
                        Toast.LENGTH_LONG
                ).show();

                navigateToLogin();
            }
        });
    }
    private void navigateToLogin() {

        Intent intent = new Intent(
                requireActivity(),
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        requireActivity().finish();
    }
}
