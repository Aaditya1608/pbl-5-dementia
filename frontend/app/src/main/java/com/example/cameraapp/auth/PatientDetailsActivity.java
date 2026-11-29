package com.example.cameraapp.auth;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.PatientDashboardActivity;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.PatientRegisterRequest;
import com.example.cameraapp.network.PatientRegisterResponse;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.TokenManager;

import java.util.Calendar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PatientDetailsActivity extends AppCompatActivity {
    String email, password,full,date;
    EditText fullname,dob;
    Button btn;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_patient_details);

        fullname = findViewById(R.id.emailLogin);
        dob = findViewById(R.id.passLogin);
        btn = findViewById(R.id.loginUser);
        email = getIntent().getStringExtra("email");
        password = getIntent().getStringExtra("password");
        dob.setOnClickListener(v -> {

            Calendar calendar = Calendar.getInstance();

            DatePickerDialog dialog = new DatePickerDialog(
                    PatientDetailsActivity.this,
                    (view, year, month, dayOfMonth) -> {

                        // ISO date format: yyyy-MM-dd
                        String selectedDate = String.format(
                                java.util.Locale.US,
                                "%04d-%02d-%02d",
                                year,
                                month + 1,
                                dayOfMonth
                        );

                        dob.setText(selectedDate);

                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );

            dialog.show();
        });

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                full = fullname.getText().toString();
                date= dob.getText().toString();
                if(full.equals("")){
                    Toast.makeText(PatientDetailsActivity.this,"Enter the name!",Toast.LENGTH_LONG).show();
                    return;
                }
                if (date.isEmpty()) {
                    Toast.makeText(
                            PatientDetailsActivity.this,
                            "Select your date of birth!",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
                PatientRegisterRequest req = new PatientRegisterRequest(
                        email,
                        password,
                        full,
                        date
                );

                btn.setEnabled(false);

                ApiService apiService = RetrofitClient.getApiService(PatientDetailsActivity.this);

                apiService.registerPatient(req).enqueue(new Callback<PatientRegisterResponse>() {
                    @Override
                    public void onResponse(Call<PatientRegisterResponse> call, Response<PatientRegisterResponse> response) {
                        btn.setEnabled(true);

                        if(response.isSuccessful() && response.body()!=null){
                            PatientRegisterResponse res = response.body();

                            TokenManager.saveToken(
                                    PatientDetailsActivity.this,
                                    res.getAccessToken()
                            );
                            TokenManager.savePatientId(
                                    PatientDetailsActivity.this,
                                    res.getPatientId()
                            );
                            TokenManager.saveRole(PatientDetailsActivity.this,"patient");
                            Toast.makeText(
                                    PatientDetailsActivity.this,
                                    res.getMessage(),
                                    Toast.LENGTH_SHORT
                            ).show();

                            Intent intent = new Intent(PatientDetailsActivity.this, PatientDashboardActivity.class);
                            intent.setFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK |
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                            );

                            startActivity(intent);
                        } else {
                            Toast.makeText(
                                    PatientDetailsActivity.this,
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
                    public void onFailure(Call<PatientRegisterResponse> call, Throwable throwable) {
                        btn.setEnabled(true);

                        Toast.makeText(PatientDetailsActivity.this,"Network Error: "+ throwable.getMessage(),Toast.LENGTH_LONG).show();
                        android.util.Log.e("REGISTER_FAILURE",throwable.getMessage(),throwable);
                    }
                });




            }
        });


    }
}