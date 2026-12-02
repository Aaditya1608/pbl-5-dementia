package com.example.cameraapp.dashboard.patient.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.network.requests.PatientRequestsResponse;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class CaregiverRequestsAdapter
        extends RecyclerView.Adapter<CaregiverRequestsAdapter.RequestViewHolder> {

    public interface OnRequestActionListener {
        void onRequestAction(
                PatientRequestsResponse request,
                String action
        );
    }

    private final List<PatientRequestsResponse> requests;
    private final OnRequestActionListener listener;

    public CaregiverRequestsAdapter(
            List<PatientRequestsResponse> requests,
            OnRequestActionListener listener
    ) {
        this.requests = requests;
        this.listener = listener;
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_caregiver_request,
                        parent,
                        false
                );

        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull RequestViewHolder holder,
            int position
    ) {

        PatientRequestsResponse request = requests.get(position);

        holder.tvName.setText(request.getCaregiver_name());
        holder.tvEmail.setText(request.getCaregiver_email());
        holder.tvStatus.setText(request.getStatus());

        holder.btnAccept.setOnClickListener(v ->
                listener.onRequestAction(request, "ACCEPT")
        );

        holder.btnReject.setOnClickListener(v ->
                listener.onRequestAction(request, "REJECT")
        );
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    public void removeRequest(int position) {

        if (position >= 0 && position < requests.size()) {
            requests.remove(position);
            notifyItemRemoved(position);
        }
    }

    static class RequestViewHolder extends RecyclerView.ViewHolder {

        TextView tvName;
        TextView tvEmail;
        TextView tvStatus;

        MaterialButton btnAccept;
        MaterialButton btnReject;

        public RequestViewHolder(@NonNull View itemView) {
            super(itemView);

            tvName = itemView.findViewById(R.id.tvCaregiverName);
            tvEmail = itemView.findViewById(R.id.tvCaregiverEmail);
            tvStatus = itemView.findViewById(R.id.tvRequestStatus);

            btnAccept = itemView.findViewById(R.id.btnAcceptRequest);
            btnReject = itemView.findViewById(R.id.btnRejectRequest);
        }
    }
}