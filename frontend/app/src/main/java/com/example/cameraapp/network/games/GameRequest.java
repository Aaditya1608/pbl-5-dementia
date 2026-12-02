package com.example.cameraapp.network.games;
public class GameRequest {
    private String game_id;
    private int score;
    private double accuracy;
    private int attempts;
    private int mistakes;
    private int duration_seconds;
    private String completed_at;
    public GameRequest(String game_id,int score,double accuracy,int attempts, int mistakes, int duration_seconds, String completed_at){
        this.game_id = game_id;
        this.score = score;
        this.accuracy = accuracy;
        this.attempts = attempts;
        this.mistakes = mistakes;
        this.duration_seconds = duration_seconds;
        this.completed_at = completed_at;
    }
}
