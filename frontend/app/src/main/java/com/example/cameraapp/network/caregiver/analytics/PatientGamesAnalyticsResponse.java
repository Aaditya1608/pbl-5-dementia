package com.example.cameraapp.network.caregiver.analytics;

import java.util.List;

public class PatientGamesAnalyticsResponse {
    private String patient_id;
    private List<GameAnalyticsItem> games;

    public String getPatient_id() {
        return patient_id;
    }

    public List<GameAnalyticsItem> getGames() {
        return games;
    }

    public static class GameAnalyticsItem {
        private String game_id;
        private int total_sessions;
        private double average_score;
        private double average_accuracy;
        private double average_duration;
        private int total_attempts;
        private int total_mistakes;

        public String getGame_id() {
            return game_id;
        }

        public int getTotal_sessions() {
            return total_sessions;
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

        public int getTotal_attempts() {
            return total_attempts;
        }

        public int getTotal_mistakes() {
            return total_mistakes;
        }
    }
}
