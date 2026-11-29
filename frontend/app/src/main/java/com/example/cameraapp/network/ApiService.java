package com.example.cameraapp.network;
import com.example.cameraapp.network.profile.PatientProfileResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface ApiService {
    @POST("api/v1/auth/patient/register")
    Call<PatientRegisterResponse> registerPatient(
            @Body PatientRegisterRequest request
    );

    @POST("api/v1/auth/caregiver/register")
    Call<CaregiverRegisterResponse> registerCaregiver(
            @Body CaregiverRegisterRequest request
    );

    @POST("api/v1/auth/login")
    Call<LoginResponse> loginUser(
            @Body LoginRequest request
    );

    @GET("/api/v1/auth/me")
    Call<PatientProfileResponse> getPatientDetails();
}
