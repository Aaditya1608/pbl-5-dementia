package com.example.cameraapp.dashboard.patient.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.adapters.CaregiverRequestsAdapter;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.requests.CaregiverRequestAction;
import com.example.cameraapp.network.requests.PatientRequestsResponse;

import java.util.ArrayList;
import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RequestsFragment extends Fragment {

    private RecyclerView rvIncomingRequests;
    private TextView tvNoRequests;

    private CaregiverRequestsAdapter adapter;
    private List<PatientRequestsResponse> requests;

    private ApiService apiService;

    public RequestsFragment() {
        // Required empty constructor
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_requests,
                container,
                false
        );

        rvIncomingRequests =
                view.findViewById(R.id.rvIncomingRequests);

        tvNoRequests =
                view.findViewById(R.id.tvNoRequests);

        rvIncomingRequests.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        requests = new ArrayList<>();

        apiService = RetrofitClient.getApiService(requireContext());

        fetchIncomingRequests();

        return view;
    }

    private void fetchIncomingRequests() {

        apiService.getIncomingRequests().enqueue(
                new Callback<List<PatientRequestsResponse>>() {

                    @Override
                    public void onResponse(
                            Call<List<PatientRequestsResponse>> call,
                            Response<List<PatientRequestsResponse>> response
                    ) {

                        if (!isAdded()) return;

                        if (response.isSuccessful()
                                && response.body() != null) {

                            requests.clear();
                            requests.addAll(response.body());

                            displayRequests();

                        } else {

                            Toast.makeText(
                                    requireContext(),
                                    "Failed to load requests: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<PatientRequestsResponse>> call,
                            Throwable t
                    ) {

                        if (!isAdded()) return;

                        Toast.makeText(
                                requireContext(),
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private void displayRequests() {

        if (requests.isEmpty()) {

            rvIncomingRequests.setVisibility(View.GONE);
            tvNoRequests.setVisibility(View.VISIBLE);

        } else {

            tvNoRequests.setVisibility(View.GONE);
            rvIncomingRequests.setVisibility(View.VISIBLE);

            adapter = new CaregiverRequestsAdapter(
                    requests,
                    this::handleRequestAction
            );

            rvIncomingRequests.setAdapter(adapter);
        }
    }

    private void handleRequestAction(
            PatientRequestsResponse request,
            String action
    ) {

        CaregiverRequestAction requestAction =
                new CaregiverRequestAction(action);

        apiService.respondToRequest(
                request.getRequestId(),
                requestAction
        ).enqueue(new Callback<ResponseBody>() {

            @Override
            public void onResponse(
                    Call<ResponseBody> call,
                    Response<ResponseBody> response
            ) {

                if (!isAdded()) return;

                if (response.isSuccessful()) {

                    String message;

                    if ("ACCEPT".equals(action)) {
                        message = "Caregiver request accepted";
                    } else {
                        message = "Caregiver request rejected";
                    }

                    Toast.makeText(
                            requireContext(),
                            message,
                            Toast.LENGTH_SHORT
                    ).show();

                    removeRequest(request);

                } else {

                    Toast.makeText(
                            requireContext(),
                            "Action failed: HTTP "
                                    + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ResponseBody> call,
                    Throwable t
            ) {

                if (!isAdded()) return;

                Toast.makeText(
                        requireContext(),
                        "Network error: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void removeRequest(
            PatientRequestsResponse request
    ) {

        int position = requests.indexOf(request);

        if (position != -1) {

            requests.remove(position);

            if (adapter != null) {
                adapter.notifyItemRemoved(position);
            }
        }

        if (requests.isEmpty()) {

            rvIncomingRequests.setVisibility(View.GONE);
            tvNoRequests.setVisibility(View.VISIBLE);
        }
    }
}