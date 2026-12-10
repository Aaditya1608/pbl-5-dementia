package com.example.cameraapp.network.caregiver.analytics;

import java.util.List;

public class PatientOverviewResponse {
    private String patient_id;
    private int total_games_played;
    private double average_score;
    private double average_accuracy;
    private double average_duration;
    private String last_game_completed;
    private List<GameBreakdownItem> games_breakdown;

    public String getPatient_id() {
        return patient_id;
    }

    public int getTotal_games_played() {
        return total_games_played;
    }

    public double getAverage_score() {
        return average_score;
    }

    public double getAverage_accuracy() {
        return average_accuracy;
    }

    public double getAverage_duration() {
        return average_duration;
    }

    public String getLast_game_completed() {
        return last_game_completed;
    }

    public List<GameBreakdownItem> getGames_breakdown() {
        return games_breakdown;
    }

    public static class GameBreakdownItem {
        private String game_id;
        private int total_sessions;

        public String getGame_id() {
            return game_id;
        }

        public int getTotal_sessions() {
            return total_sessions;
        }
    }
}
