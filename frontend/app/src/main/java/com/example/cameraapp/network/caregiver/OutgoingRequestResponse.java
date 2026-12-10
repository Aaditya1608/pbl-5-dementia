package com.example.cameraapp.network.caregiver;

public class OutgoingRequestResponse {
    private String request_id;
    private String patient_id;
    private String patient_name;
    private String patient_email;
    private String status;

    public String getRequest_id() {
        return request_id;
    }
    public String getPatient_id() {
        return patient_id;
    }

    public String getPatient_name() {
        return patient_name;
    }

    public String getPatient_email() {
        return patient_email;
    }

    public String getStatus() {
        return status;
    }

}