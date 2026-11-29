package com.example.cameraapp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.caregiver.CaregiverDashboardActivity;
import com.example.cameraapp.dashboard.patient.PatientDashboardActivity;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.LoginRequest;

import com.example.cameraapp.network.LoginResponse;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.TokenManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {
    EditText e,pass;
    Button btnLogin;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        e = findViewById(R.id.emailLogin);
        pass = findViewById(R.id.passLogin);
        btnLogin = findViewById(R.id.loginUser);

        btnLogin.setOnClickListener(v -> {

            String email = e.getText().toString().trim();
            String password = pass.getText().toString();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                        LoginActivity.this,
                        "Enter email and password",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            LoginRequest request = new LoginRequest(email, password);

            btnLogin.setEnabled(false);

            ApiService apiService =
                    RetrofitClient.getApiService(LoginActivity.this);

            apiService.loginUser(request).enqueue(
                    new Callback<LoginResponse>() {

                        @Override
                        public void onResponse(
                                Call<LoginResponse> call,
                                Response<LoginResponse> response
                        ) {

                            btnLogin.setEnabled(true);

                            if (response.isSuccessful()
                                    && response.body() != null) {

                                LoginResponse result = response.body();

                                // Verify the selected role matches the account


                                // Save authentication details
                                TokenManager.saveToken(
                                        LoginActivity.this,
                                        result.getAccessToken()
                                );

                                TokenManager.saveRole(
                                        LoginActivity.this,
                                        result.getRole()
                                );

                                // Save correct profile ID
                                if ("patient".equalsIgnoreCase(
                                        result.getRole())) {

                                    TokenManager.savePatientId(
                                            LoginActivity.this,
                                            result.getProfileId()
                                    );

                                    Intent intent = new Intent(
                                            LoginActivity.this,
                                            PatientDashboardActivity.class
                                    );

                                    intent.setFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    );

                                    startActivity(intent);

                                } else if ("caregiver".equalsIgnoreCase(
                                        result.getRole())) {

                                    TokenManager.saveCaregiverId(
                                            LoginActivity.this,
                                            result.getProfileId()
                                    );

                                    Intent intent = new Intent(
                                            LoginActivity.this,
                                            CaregiverDashboardActivity.class
                                    );

                                    intent.setFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    );

                                    startActivity(intent);
                                }

                            } else {
                                Toast.makeText(
                                        LoginActivity.this,
                                        "Login failed: " + response.code(),
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }

                        @Override
                        public void onFailure(
                                Call<LoginResponse> call,
                                Throwable t
                        ) {

                            btnLogin.setEnabled(true);

                            Toast.makeText(
                                    LoginActivity.this,
                                    "Network error: " + t.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );
        });


    }
}