package com.example.cameraapp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.caregiver.CaregiverDashboardActivity;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.CaregiverRegisterRequest;
import com.example.cameraapp.network.CaregiverRegisterResponse;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.TokenManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CaregiverDetailsActivity extends AppCompatActivity {
    String email, password,full,phone;
    EditText fullname,phonenumber;
    Button btn;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_caregiver_details);
        fullname = findViewById(R.id.emailLogin);
        phonenumber = findViewById(R.id.passLogin);
        btn = findViewById(R.id.loginUser);
        email = getIntent().getStringExtra("email");
        password = getIntent().getStringExtra("password");

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                full = fullname.getText().toString();
                phone= phonenumber.getText().toString();
                if(full.equals("")){
                    Toast.makeText(CaregiverDetailsActivity.this,"Enter the name!",Toast.LENGTH_LONG).show();
                    return;
                }
                if (phone.isEmpty()) {
                    Toast.makeText(
                            CaregiverDetailsActivity.this,
                            "Enter your phone number!",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
                CaregiverRegisterRequest req = new CaregiverRegisterRequest(
                        email,
                        password,
                        full,
                        phone
                );
                btn.setEnabled(false);

                ApiService apiService = RetrofitClient.getApiService(CaregiverDetailsActivity.this);
                apiService.registerCaregiver(req).enqueue(new Callback<CaregiverRegisterResponse>() {
                    @Override
                    public void onResponse(Call<CaregiverRegisterResponse> call, Response<CaregiverRegisterResponse> response) {
                        btn.setEnabled(true);

                        if(response.isSuccessful() && response.body()!=null){
                            CaregiverRegisterResponse res = response.body();

                            TokenManager.saveToken(CaregiverDetailsActivity.this,
                                    res.getAccessToken());
                            TokenManager.saveCaregiverId(CaregiverDetailsActivity.this,
                                    res.getCaregiverId());
                            TokenManager.saveRole(CaregiverDetailsActivity.this,"caregiver");
                            Toast.makeText(
                                    CaregiverDetailsActivity.this,
                                    res.getMessage(),
                                    Toast.LENGTH_SHORT
                            ).show();

                            Intent intent = new Intent(CaregiverDetailsActivity.this, CaregiverDashboardActivity.class);
                            intent.setFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK |
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                            );

                            startActivity(intent);

                        }
                        else{
                            Toast.makeText(
                                    CaregiverDetailsActivity.this,
                                    "Registration failed: " + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();

                            try {
                                if (response.errorBody() != null) {
                                    String error = response.errorBody().string();

                                    android.util.Log.e(
                                            "REGISTER_ERROR",
                                            error
                                    );
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<CaregiverRegisterResponse> call, Throwable throwable) {
                        btn.setEnabled(true);

                        Toast.makeText(CaregiverDetailsActivity.this,"Network Error: "+ throwable.getMessage(),Toast.LENGTH_LONG).show();
                        android.util.Log.e("REGISTER_FAILURE",throwable.getMessage(),throwable);
                    }
                });
            }
        });
    }
}