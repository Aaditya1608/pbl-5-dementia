package com.example.cameraapp.network.gameprogress;

public class GameProgressResponse {

    private String id;
    private String patient_id;
    private String game_id;

    private int score;
    private double accuracy;
    private int attempts;
    private int mistakes;
    private int duration_seconds;

    private String completed_at;
    private String created_at;

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patient_id;
    }

    public String getGameId() {
        return game_id;
    }

    public int getScore() {
        return score;
    }

    public double getAccuracy() {
        return accuracy;
    }

    public int getAttempts() {
        return attempts;
    }

    public int getMistakes() {
        return mistakes;
    }

    public int getDurationSeconds() {
        return duration_seconds;
    }

    public String getCompletedAt() {
        return completed_at;
    }

    public String getCreatedAt() {
        return created_at;
    }
}