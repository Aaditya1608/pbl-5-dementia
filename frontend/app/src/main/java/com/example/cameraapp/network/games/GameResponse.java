package com.example.cameraapp.network.games;

public class GameResponse {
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
    public String getPatient_id() {
        return patient_id;
    }
    public String getGame_id() {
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

    public int getDuration_seconds() {
        return duration_seconds;
    }

    public String getCompleted_at() {
        return completed_at;
    }

    public String getCreated_at() {
        return created_at;
    }
}
