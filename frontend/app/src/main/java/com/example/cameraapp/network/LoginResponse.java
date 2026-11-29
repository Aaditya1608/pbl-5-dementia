package com.example.cameraapp.network;

public class LoginResponse {
    private String message;
    private String access_token;
    private String token_type;
    private String user_id;
    private String role;
    private String profile_id;
    private String full_name;


    public String getMessage() {
        return message;
    }

    public String getAccessToken() {
        return access_token;
    }

    public String getTokenType() {
        return token_type;
    }

    public String getUserId() {
        return user_id;
    }

    public String getRole() {
        return role;
    }
    public String getProfileId() {
        return profile_id;
    }


    public String getFullName() {
        return full_name;
    }


}
