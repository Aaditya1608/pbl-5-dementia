package com.example.cameraapp.network.caregiver.analytics;

import java.util.List;

public class PatientTrendsResponse {
    private String patient_id;
    private String interval;
    private List<TrendPoint> trends;

    public String getPatient_id() {
        return patient_id;
    }

    public String getInterval() {
        return interval;
    }

    public List<TrendPoint> getTrends() {
        return trends;
    }

    public static class TrendPoint {
        private String period;
        private int total_sessions;
        private double average_score;
        private double average_accuracy;
        private double average_duration;
        private int total_mistakes;

        public TrendPoint() {
        }

        public TrendPoint(
                String period,
                int total_sessions,
                double average_score,
                double average_accuracy,
                double average_duration,
                int total_mistakes
        ) {
            this.period = period;
            this.total_sessions = total_sessions;
            this.average_score = average_score;
            this.average_accuracy = average_accuracy;
            this.average_duration = average_duration;
            this.total_mistakes = total_mistakes;
        }

        public String getPeriod() {
            return period;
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

        public int getTotal_mistakes() {
            return total_mistakes;
        }
    }
}
