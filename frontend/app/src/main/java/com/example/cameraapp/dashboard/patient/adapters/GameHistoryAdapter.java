package com.example.cameraapp.dashboard.patient.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.network.gameprogress.GameProgressResponse;
import com.example.cameraapp.network.gameprogress.GameNameUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GameHistoryAdapter
        extends RecyclerView.Adapter<GameHistoryAdapter.HistoryViewHolder> {

    public interface OnHistoryClickListener {
        void onHistoryClick(GameProgressResponse progress);
    }

    private final List<GameProgressResponse> progressList;
    private final OnHistoryClickListener listener;

    public GameHistoryAdapter(
            List<GameProgressResponse> progressList,
            OnHistoryClickListener listener
    ) {
        this.progressList = progressList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_game_history,
                        parent,
                        false
                );

        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull HistoryViewHolder holder,
            int position
    ) {

        GameProgressResponse progress = progressList.get(position);

        holder.tvGameName.setText(
                GameNameUtils.getGameName(progress.getGameId())
        );

        holder.tvDate.setText(
                formatDate(progress.getCompletedAt())
        );

        holder.tvScore.setText(
                String.valueOf(progress.getScore())
        );

        holder.tvAccuracy.setText(
                String.format(
                        Locale.getDefault(),
                        "%.0f%%",
                        progress.getAccuracy()
                )
        );

        holder.tvDuration.setText(
                formatDuration(progress.getDurationSeconds())
        );

        holder.itemView.setOnClickListener(v ->
                listener.onHistoryClick(progress)
        );
    }

    @Override
    public int getItemCount() {
        return progressList.size();
    }

    private String formatDuration(int seconds) {

        int minutes = seconds / 60;
        int remainingSeconds = seconds % 60;

        return String.format(
                Locale.getDefault(),
                "%d:%02d",
                minutes,
                remainingSeconds
        );
    }

    private String formatDate(String dateString) {

        if (dateString == null || dateString.isEmpty()) {
            return "Date unavailable";
        }

        try {

            SimpleDateFormat inputFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                            Locale.getDefault()
                    );

            Date date = inputFormat.parse(dateString);

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat(
                            "MMM dd, yyyy · hh:mm a",
                            Locale.getDefault()
                    );

            return outputFormat.format(date);

        } catch (Exception e) {
            return dateString;
        }
    }

    static class HistoryViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvGameName;
        TextView tvDate;
        TextView tvScore;
        TextView tvAccuracy;
        TextView tvDuration;

        public HistoryViewHolder(@NonNull View itemView) {

            super(itemView);

            tvGameName =
                    itemView.findViewById(R.id.tvHistoryGameName);

            tvDate =
                    itemView.findViewById(R.id.tvHistoryDate);

            tvScore =
                    itemView.findViewById(R.id.tvHistoryScore);

            tvAccuracy =
                    itemView.findViewById(R.id.tvHistoryAccuracy);

            tvDuration =
                    itemView.findViewById(R.id.tvHistoryDuration);
        }
    }
}