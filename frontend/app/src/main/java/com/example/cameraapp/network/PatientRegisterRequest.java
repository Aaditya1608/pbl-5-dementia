package com.example.cameraapp.network;

public class PatientRegisterRequest {
    private String email;
    private String password;
    private String full_name;
    private String dob;

    public PatientRegisterRequest(String email, String password,
                                  String full_name, String dob) {
        this.email = email;
        this.password = password;
        this.full_name = full_name;
        this.dob = dob;
    }
}
