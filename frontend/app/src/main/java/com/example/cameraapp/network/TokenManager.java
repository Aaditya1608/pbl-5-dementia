package com.example.cameraapp.network;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenManager {

    private static final String PREF_NAME = "auth_prefs";

    private static final String TOKEN_KEY = "access_token";
    private static final String PATIENT_ID_KEY = "patient_id";
    private static final String CAREGIVER_ID_KEY = "caregiver_id";
    private static final String ROLE_KEY = "role";

    // Save access token
    public static void saveToken(Context context, String token) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        prefs.edit()
                .putString(TOKEN_KEY, token)
                .apply();
    }

    // Get access token
    public static String getToken(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        return prefs.getString(TOKEN_KEY, null);
    }

    // Save patient ID
    public static void savePatientId(Context context, String patientId) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        prefs.edit()
                .putString(PATIENT_ID_KEY, patientId)
                .apply();
    }

    // Get patient ID
    public static String getPatientId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        return prefs.getString(PATIENT_ID_KEY, null);
    }

    // Save caregiver ID
    public static void saveCaregiverId(Context context, String caregiverId) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        prefs.edit()
                .putString(CAREGIVER_ID_KEY, caregiverId)
                .apply();
    }

    // Get caregiver ID
    public static String getCaregiverId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        return prefs.getString(CAREGIVER_ID_KEY, null);
    }

    // Save logged-in role
    public static void saveRole(Context context, String role) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        prefs.edit()
                .putString(ROLE_KEY, role)
                .apply();
    }

    // Get logged-in role
    public static String getRole(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        return prefs.getString(ROLE_KEY, null);
    }

    // Clear all saved authentication data during logout
    public static void clear(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        prefs.edit()
                .clear()
                .apply();
    }
}