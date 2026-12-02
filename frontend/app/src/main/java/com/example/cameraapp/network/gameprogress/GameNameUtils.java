package com.example.cameraapp.network.gameprogress;

public class GameNameUtils {

    public static String getGameName(String gameId) {

        if ("GAME_001".equals(gameId)) {
            return "Memory Match";
        }

        if ("GAME_002".equals(gameId)) {
            return "Sequence Memory";
        }

        if ("GAME_003".equals(gameId)) {
            return "Object Recognition";
        }

        return "Unknown Game";
    }

    public static String getGameId(String gameName) {

        if ("Memory Match".equals(gameName)) {
            return "GAME_001";
        }

        if ("Sequence Memory".equals(gameName)) {
            return "GAME_002";
        }

        if ("Object Recognition".equals(gameName)) {
            return "GAME_003";
        }

        return null;
    }
}