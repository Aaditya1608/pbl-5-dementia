package com.example.cameraapp.dashboard.patient.fragments;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.example.cameraapp.MainActivity;
import com.example.cameraapp.R;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.TokenManager;
import com.example.cameraapp.network.profile.PatientProfileResponse;
import com.google.android.material.button.MaterialButton;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link ProfileFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class ProfileFragment extends Fragment {
    private TextView ppFullName, ppEmail, ppDob;
    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;
    private MaterialButton btnLogout;

    private ApiService apiService;

    public ProfileFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment ProfileFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static ProfileFragment newInstance(String param1, String param2) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        ppDob = view.findViewById(R.id.ppDob);
        ppEmail = view.findViewById(R.id.ppEmail);
        ppFullName = view.findViewById(R.id.ppFullName);
        btnLogout = view.findViewById(R.id.btn_logoutP);
        btnLogout.setOnClickListener(v -> logout());

        apiService = RetrofitClient.getApiService(requireContext());
        getPatientProfile();
        return view;
    }
    private void getPatientProfile(){
        ApiService apiService = RetrofitClient.getApiService(requireContext());

        Call<PatientProfileResponse> call= apiService.getPatientDetails();

        call.enqueue(new Callback<PatientProfileResponse>() {
            @Override
            public void onResponse(
                    Call<PatientProfileResponse> call,
                    Response<PatientProfileResponse> response) {

                if (response.isSuccessful() && response.body() != null) {

                    PatientProfileResponse patient = response.body();

                    ppFullName.setText(patient.getPatientFullName());
                    ppEmail.setText(patient.getPatientEmail());
                    ppDob.setText(patient.getDob());

                    Log.d("PROFILE_API", "Profile loaded successfully");

                } else {

                    Log.e("PROFILE_API", "HTTP Code: " + response.code());

                    if (response.errorBody() != null) {
                        try {
                            Log.e("PROFILE_API", "Error Body: " + response.errorBody().string());
                        } catch (Exception e) {
                            Log.e("PROFILE_API", "Could not read error body", e);
                        }
                    }

                    Toast.makeText(
                            requireContext(),
                            "Failed to load profile. HTTP " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<PatientProfileResponse> call, Throwable throwable) {
                Toast.makeText(
                        requireContext(),
                        "Network error: " + throwable.getMessage(),
                        Toast.LENGTH_LONG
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