package com.example.cameraapp.network.requests;

public class PatientRequestsResponse {
    private String request_id;
    private String caregiver_id;
    private String caregiver_name;
    private String caregiver_email;
    private String status;

    public String getRequestId() {
        return request_id;
    }
    public String getCaregiver_id(){ return caregiver_id;}

    public String getCaregiver_name() {
        return caregiver_name;
    }

    public String getCaregiver_email() {
        return caregiver_email;
    }

    public String getStatus() {
        return status;
    }
}
