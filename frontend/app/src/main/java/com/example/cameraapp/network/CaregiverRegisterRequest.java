package com.example.cameraapp.network;

public class CaregiverRegisterRequest {
    private String email;
    private String password;
    private String full_name;
    private String phone_number;

    public CaregiverRegisterRequest(String email, String password,
                                  String full_name, String phone_number) {
        this.email = email;
        this.password = password;
        this.full_name = full_name;
        this.phone_number = phone_number;
    }
}
