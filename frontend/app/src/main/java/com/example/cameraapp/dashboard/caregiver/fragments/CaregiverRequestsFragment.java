
package com.example.cameraapp.dashboard.caregiver.fragments;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.caregiver.adapters.OutgoingRequestsAdapter;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.caregiver.CancelCaregiverRequest;
import com.example.cameraapp.network.caregiver.CreateCaregiverRequest;
import com.example.cameraapp.network.caregiver.OutgoingRequestResponse;
import com.google.android.material.button.MaterialButton;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CaregiverRequestsFragment extends Fragment {

    private EditText etPatientEmail;
    private MaterialButton btnSendRequest;
    private RecyclerView rvRequests;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    private OutgoingRequestsAdapter adapter;
    private ApiService apiService;

    private boolean isLoadingRequests = false;
    private boolean isSendingRequest = false;
    private int pendingCancellations = 0;

    public CaregiverRequestsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_caregiver_requests,
                container,
                false
        );

        etPatientEmail = view.findViewById(R.id.et_patient_email);
        btnSendRequest = view.findViewById(R.id.btn_send_request);
        rvRequests = view.findViewById(R.id.rv_outgoing_requests);
        progressBar = view.findViewById(R.id.progress_bar);
        tvEmpty = view.findViewById(R.id.tv_empty);

        rvRequests.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        adapter = new OutgoingRequestsAdapter(this::cancelRequest);
        rvRequests.setAdapter(adapter);

        apiService = RetrofitClient.getApiService(requireContext());

        btnSendRequest.setOnClickListener(v -> sendRequest());

        fetchOutgoingRequests();

        return view;
    }

    // Fetch outgoing requests
    private void fetchOutgoingRequests() {

        if (!isAdded() || isLoadingRequests) return;

        isLoadingRequests = true;

        progressBar.setVisibility(View.VISIBLE);
        rvRequests.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);

        apiService.getOutgoingRequests().enqueue(
                new Callback<List<OutgoingRequestResponse>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<OutgoingRequestResponse>> call,
                            @NonNull Response<List<OutgoingRequestResponse>> response) {

                        if (!isAdded()) return;

                        isLoadingRequests = false;
                        progressBar.setVisibility(View.GONE);

                        if (response.isSuccessful() && response.body() != null) {

                            List<OutgoingRequestResponse> requests = response.body();

                            adapter.setRequests(requests);

                            if (requests.isEmpty()) {
                                tvEmpty.setText(
                                        "You haven't sent any requests yet."
                                );
                                tvEmpty.setVisibility(View.VISIBLE);
                                rvRequests.setVisibility(View.GONE);
                            } else {
                                rvRequests.setVisibility(View.VISIBLE);
                                tvEmpty.setVisibility(View.GONE);
                            }

                        } else {
                            tvEmpty.setText("Unable to load outgoing requests.");
                            tvEmpty.setVisibility(View.VISIBLE);

                            Toast.makeText(
                                    requireContext(),
                                    "Failed to fetch requests: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<OutgoingRequestResponse>> call,
                            @NonNull Throwable t) {

                        if (!isAdded()) return;

                        isLoadingRequests = false;
                        progressBar.setVisibility(View.GONE);

                        tvEmpty.setText("Network error. Please try again.");
                        tvEmpty.setVisibility(View.VISIBLE);

                        Toast.makeText(
                                requireContext(),
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    // Send caregiver request

    // Send caregiver request
    private void sendRequest() {

        String email = etPatientEmail.getText()
                .toString()
                .trim();

        if (TextUtils.isEmpty(email)) {
            etPatientEmail.setError("Enter patient's email");
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etPatientEmail.setError("Enter a valid email");
            return;
        }

        if (isSendingRequest) return;

        isSendingRequest = true;
        btnSendRequest.setEnabled(false);

        CreateCaregiverRequest request =
                new CreateCaregiverRequest(email);

        Log.d("SEND_REQUEST", "========== REQUEST START ==========");
        Log.d("SEND_REQUEST", "Patient Email: " + email);

        apiService.createCaregiverRequest(request).enqueue(
                new Callback<ResponseBody>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<ResponseBody> call,
                            @NonNull Response<ResponseBody> response) {

                        if (!isAdded()) return;

                        isSendingRequest = false;
                        btnSendRequest.setEnabled(true);

                        Log.d("SEND_REQUEST", "HTTP Code: " + response.code());

                        if (response.isSuccessful()) {

                            Log.d("SEND_REQUEST", "Request successful");

                            etPatientEmail.setText("");

                            Toast.makeText(
                                    requireContext(),
                                    "Caregiver request sent successfully!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            fetchOutgoingRequests();

                        } else {

                            String errorBody = "No error body";

                            try {
                                if (response.errorBody() != null) {
                                    errorBody = response.errorBody().string();
                                }
                            } catch (Exception e) {
                                Log.e("SEND_REQUEST",
                                        "Error reading error body", e);
                            }

                            Log.e("SEND_REQUEST",
                                    "========== REQUEST FAILED ==========");
                            Log.e("SEND_REQUEST",
                                    "HTTP Code: " + response.code());
                            Log.e("SEND_REQUEST",
                                    "Message: " + response.message());
                            Log.e("SEND_REQUEST",
                                    "Error Body: " + errorBody);
                            Log.e("SEND_REQUEST",
                                    "Request URL: " + call.request().url());
                            Log.e("SEND_REQUEST",
                                    "Request Method: " + call.request().method());

                            Toast.makeText(
                                    requireContext(),
                                    "Unable to send request: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        Log.d("SEND_REQUEST", "========== REQUEST END ==========");
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ResponseBody> call,
                            @NonNull Throwable t) {

                        if (!isAdded()) return;

                        isSendingRequest = false;
                        btnSendRequest.setEnabled(true);

                        Log.e("SEND_REQUEST",
                                "========== NETWORK FAILURE ==========");
                        Log.e("SEND_REQUEST",
                                "Error: " + t.getMessage(), t);
                        Log.e("SEND_REQUEST",
                                "Request URL: " + call.request().url());

                        Toast.makeText(
                                requireContext(),
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }


    // Cancel outgoing request
    private void cancelRequest(String requestId) {

        if (requestId == null || requestId.trim().isEmpty()) {
            Toast.makeText(
                    requireContext(),
                    "Invalid request ID",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        pendingCancellations++;

        apiService.cancelCaregiverRequest(
                requestId,
                new CancelCaregiverRequest()
        ).enqueue(
                new Callback<ResponseBody>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<ResponseBody> call,
                            @NonNull Response<ResponseBody> response) {

                        if (!isAdded()) return;

                        pendingCancellations--;

                        if (response.isSuccessful()) {

                            Toast.makeText(
                                    requireContext(),
                                    "Request cancelled successfully",
                                    Toast.LENGTH_SHORT
                            ).show();

                            fetchOutgoingRequests();

                        } else {

                            try {
                                String error = response.errorBody() != null
                                        ? response.errorBody().string()
                                        : "No error body";

                                android.util.Log.e(
                                        "CANCEL_REQUEST",
                                        "HTTP Code: " + response.code()
                                                + "\nError: " + error
                                                + "\nRequest ID: " + requestId
                                );

                            } catch (Exception e) {
                                e.printStackTrace();
                            }

                            Toast.makeText(
                                    requireContext(),
                                    "Unable to cancel request: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ResponseBody> call,
                            @NonNull Throwable t) {

                        if (!isAdded()) return;

                        pendingCancellations--;

                        Toast.makeText(
                                requireContext(),
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }
}
