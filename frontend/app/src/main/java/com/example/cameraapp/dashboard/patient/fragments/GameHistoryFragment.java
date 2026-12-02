package com.example.cameraapp.dashboard.patient.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.GameHistoryDetailsActivity;
import com.example.cameraapp.dashboard.patient.adapters.GameHistoryAdapter;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.gameprogress.GameProgressResponse;
import com.example.cameraapp.network.gameprogress.GameNameUtils;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GameHistoryFragment extends Fragment {

    private Spinner spinnerGameFilter;

    private RecyclerView rvGameHistory;

    private TextView tvNoGames;

    private ApiService apiService;

    private List<GameProgressResponse> progressList;

    private GameHistoryAdapter adapter;

    private boolean firstSelection = true;

    public GameHistoryFragment() {
        // Required empty constructor
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_game_history,
                container,
                false
        );

        spinnerGameFilter =
                view.findViewById(R.id.spinnerGameFilter);

        rvGameHistory =
                view.findViewById(R.id.rvGameHistory);

        tvNoGames =
                view.findViewById(R.id.tvNoGames);

        rvGameHistory.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        progressList = new ArrayList<>();

        apiService =
                RetrofitClient.getApiService(requireContext());

        setupFilter();

        fetchGameHistory(null);

        return view;
    }

    private void setupFilter() {

        String[] gameNames = {
                "All Games",
                "Memory Match",
                "Sequence Memory",
                "Object Recognition"
        };

        ArrayAdapter<String> spinnerAdapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        gameNames
                );

        spinnerAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerGameFilter.setAdapter(spinnerAdapter);

        spinnerGameFilter.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        if (firstSelection) {
                            firstSelection = false;
                            return;
                        }

                        String selectedGame =
                                spinnerGameFilter
                                        .getSelectedItem()
                                        .toString();

                        String gameId =
                                GameNameUtils.getGameId(selectedGame);

                        fetchGameHistory(gameId);
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {
                    }
                }
        );
    }

    private void fetchGameHistory(String gameId) {

        apiService.getAllGameProgress(gameId).enqueue(
                new Callback<List<GameProgressResponse>>() {

                    @Override
                    public void onResponse(
                            Call<List<GameProgressResponse>> call,
                            Response<List<GameProgressResponse>> response
                    ) {

                        if (!isAdded()) return;

                        if (response.isSuccessful()
                                && response.body() != null) {

                            progressList.clear();

                            progressList.addAll(response.body());

                            displayHistory();

                        } else {

                            Toast.makeText(
                                    requireContext(),
                                    "Failed to load game history: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<GameProgressResponse>> call,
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

    private void displayHistory() {

        if (progressList.isEmpty()) {

            rvGameHistory.setVisibility(View.GONE);

            tvNoGames.setVisibility(View.VISIBLE);

        } else {

            tvNoGames.setVisibility(View.GONE);

            rvGameHistory.setVisibility(View.VISIBLE);

            adapter = new GameHistoryAdapter(
                    progressList,
                    this::openGameDetails
            );

            rvGameHistory.setAdapter(adapter);
        }
    }

    private void openGameDetails(
            GameProgressResponse progress
    ) {

        android.content.Intent intent =
                new android.content.Intent(
                        requireContext(),
                        GameHistoryDetailsActivity.class
                );

        intent.putExtra(
                "session_id",
                progress.getId()
        );

        startActivity(intent);
    }
}