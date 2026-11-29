package com.example.cameraapp.network;

public class CaregiverRegisterResponse {
    private String message;
    private String access_token;
    private String token_type;
    private String user_id;
    private String caregiver_id;
    private String email;
    private String full_name;
    private String phone_number;
    private String role;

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

    public String getCaregiverId() {
        return caregiver_id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return full_name;
    }

    public String getPhoneNumber() {
        return phone_number;
    }

    public String getRole() {
        return role;
    }
}
