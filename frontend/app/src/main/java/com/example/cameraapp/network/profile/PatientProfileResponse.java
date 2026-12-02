package com.example.cameraapp.network.profile;

public class PatientProfileResponse {
    private String patient_id;
    private String email;
    private String full_name;
    private String dob;

    public String getPatientId(){ return patient_id;}
    public String getPatientEmail(){ return email;}
    public String getPatientFullName(){ return full_name;}
    public String getDob(){ return dob;}

}
