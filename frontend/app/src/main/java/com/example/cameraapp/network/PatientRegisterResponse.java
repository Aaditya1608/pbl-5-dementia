package com.example.cameraapp.network;

public class PatientRegisterResponse {

    private String message;
    private String access_token;
    private String token_type;
    private String user_id;
    private String patient_id;
    private String email;
    private String full_name;
    private String dob;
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

    public String getPatientId() {
        return patient_id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return full_name;
    }

    public String getDob() {
        return dob;
    }

    public String getRole() {
        return role;
    }
}