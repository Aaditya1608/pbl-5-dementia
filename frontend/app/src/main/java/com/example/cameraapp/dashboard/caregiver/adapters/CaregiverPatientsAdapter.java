
package com.example.cameraapp.dashboard.caregiver.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.network.caregiver.CaregiverPatientResponse;

import java.util.ArrayList;
import java.util.List;

public class CaregiverPatientsAdapter
        extends RecyclerView.Adapter<CaregiverPatientsAdapter.PatientViewHolder> {

    public interface OnPatientClickListener {
        void onPatientClick(CaregiverPatientResponse patient);
    }

    private final List<CaregiverPatientResponse> patients = new ArrayList<>();
    private final OnPatientClickListener listener;

    public CaregiverPatientsAdapter() {
        this(null);
    }

    public CaregiverPatientsAdapter(OnPatientClickListener listener) {
        this.listener = listener;
    }

    public void setPatients(List<CaregiverPatientResponse> newPatients) {
        patients.clear();

        if (newPatients != null) {
            patients.addAll(newPatients);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_caregiver_patient, parent, false);

        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull PatientViewHolder holder, int position) {

        CaregiverPatientResponse patient = patients.get(position);

        holder.tvName.setText(patient.getFull_name());
        holder.tvEmail.setText(patient.getEmail());

        String dob = patient.getDob();

        if (dob != null && !dob.isEmpty()) {
            holder.tvDob.setText("Date of Birth: " + dob);
        } else {
            holder.tvDob.setText("Date of Birth: Not available");
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPatientClick(patient);
            }
        });
    }

    @Override
    public int getItemCount() {
        return patients.size();
    }

    static class PatientViewHolder extends RecyclerView.ViewHolder {

        TextView tvName, tvEmail, tvDob;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);

            tvName = itemView.findViewById(R.id.tv_patient_name);
            tvEmail = itemView.findViewById(R.id.tv_patient_email);
            tvDob = itemView.findViewById(R.id.tv_patient_dob);
        }
    }
}
