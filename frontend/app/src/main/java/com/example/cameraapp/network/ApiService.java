package com.example.cameraapp.network;
import com.example.cameraapp.network.caregiver.CancelCaregiverRequest;
import com.example.cameraapp.network.gameprogress.GameProgressResponse;
import com.example.cameraapp.network.games.GameRequest;
import com.example.cameraapp.network.games.GameResponse;
import com.example.cameraapp.network.profile.PatientProfileResponse;
import com.example.cameraapp.network.requests.CaregiverRequestAction;
import com.example.cameraapp.network.requests.PatientRequestsResponse;
import com.example.cameraapp.network.caregiver.CaregiverPatientResponse;
import com.example.cameraapp.network.caregiver.OutgoingRequestResponse;
import com.example.cameraapp.network.caregiver.CaregiverProfileResponse;
import com.example.cameraapp.network.caregiver.CreateCaregiverRequest;
import com.example.cameraapp.network.caregiver.analytics.PatientGamesAnalyticsResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientOverviewResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientTrendsResponse;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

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

    @GET("/api/v1/auth/patient/me")
    Call<PatientProfileResponse> getPatientDetails();

    @GET("/api/v1/caregiver-requests/incoming")
    Call<List<PatientRequestsResponse>> getIncomingRequests();

    @PATCH("/api/v1/caregiver-requests/{request_id}")
    Call<ResponseBody> respondToRequest(
            @Path("request_id") String requestId,
            @Body CaregiverRequestAction action
    );

    @GET("/api/v1/game-progress/")
    Call<List<GameProgressResponse>> getAllGameProgress(
            @Query("game_id") String gameId
    );

    @GET("/api/v1/game-progress/{session_id}")
    Call<GameProgressResponse> getGameProgressDetails(
            @Path("session_id") String sessionId
    );

    @POST("/api/v1/game-progress/")
    Call<GameResponse> postGameProgress(
            @Body GameRequest request
    );
    // Caregiver: Associated patients
    @GET("api/v1/caregiver-requests/patients")
    Call<List<CaregiverPatientResponse>> getCaregiverPatients();

    // Caregiver: Outgoing requests
    @GET("api/v1/caregiver-requests/sent")
    Call<List<OutgoingRequestResponse>> getOutgoingRequests();

    // Caregiver: Create request
    @POST("api/v1/caregiver-requests/")
    Call<ResponseBody> createCaregiverRequest(
            @Body CreateCaregiverRequest request
    );

    // Caregiver: Cancel outgoing request

    @PATCH("api/v1/caregiver-requests/cancel/{request_id}")
    Call<ResponseBody> cancelCaregiverRequest(
            @Path("request_id") String requestId,
            @Body CancelCaregiverRequest request
    );


    // Caregiver: Profile
    @GET("api/v1/auth/caregiver/me")
    Call<CaregiverProfileResponse> getCaregiverProfile();

    @POST("api/v1/auth/logout")
    Call<ResponseBody> logoutUser();

    // Caregiver: Individual patient analytics
    @GET("api/v1/analytics/patients/{patient_id}/overview")
    Call<PatientOverviewResponse> getPatientAnalyticsOverview(
            @Path("patient_id") String patientId
    );

    @GET("api/v1/analytics/patients/{patient_id}/trends")
    Call<PatientTrendsResponse> getPatientAnalyticsTrends(
            @Path("patient_id") String patientId,
            @Query("interval") String interval,
            @Query("from_date") String fromDate,
            @Query("to_date") String toDate
    );

    @GET("api/v1/analytics/patients/{patient_id}/games")
    Call<PatientGamesAnalyticsResponse> getPatientAnalyticsGames(
            @Path("patient_id") String patientId
    );

    @GET("api/v1/analytics/patients/{patient_id}/reports")
    Call<PatientReportsResponse> getPatientAnalyticsReports(
            @Path("patient_id") String patientId,
            @Query("from_date") String fromDate,
            @Query("to_date") String toDate
    );
}
