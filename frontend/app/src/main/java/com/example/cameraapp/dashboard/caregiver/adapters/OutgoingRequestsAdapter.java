package com.example.cameraapp.dashboard.caregiver.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.network.caregiver.OutgoingRequestResponse;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OutgoingRequestsAdapter
        extends RecyclerView.Adapter<OutgoingRequestsAdapter.RequestViewHolder> {

    public interface OnCancelClickListener {
        void onCancelClick(String requestId);
    }

    private final List<OutgoingRequestResponse> requests = new ArrayList<>();
    private final OnCancelClickListener listener;

    public OutgoingRequestsAdapter(OnCancelClickListener listener) {
        this.listener = listener;
    }

    public void setRequests(List<OutgoingRequestResponse> newRequests) {
        requests.clear();

        if (newRequests != null) {
            requests.addAll(newRequests);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_outgoing_request, parent, false);

        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull RequestViewHolder holder, int position) {

        OutgoingRequestResponse request = requests.get(position);

        holder.tvName.setText(request.getPatient_name());
        holder.tvEmail.setText(request.getPatient_email());

        String status = request.getStatus();

        if (status == null) {
            status = "Unknown";
        }

        holder.tvStatus.setText(
                status.substring(0, 1).toUpperCase(Locale.ROOT)
                        + status.substring(1).toLowerCase(Locale.ROOT)
        );

        boolean isPending = "pending".equalsIgnoreCase(status);

        holder.btnCancel.setVisibility(
                isPending ? View.VISIBLE : View.GONE
        );

        holder.btnCancel.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCancelClick(request.getRequest_id());
            }
        });
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    static class RequestViewHolder extends RecyclerView.ViewHolder {

        TextView tvName, tvEmail, tvStatus;
        MaterialButton btnCancel;

        public RequestViewHolder(@NonNull View itemView) {
            super(itemView);

            tvName = itemView.findViewById(R.id.tv_patient_name);
            tvEmail = itemView.findViewById(R.id.tv_patient_email);
            tvStatus = itemView.findViewById(R.id.tv_request_status);
            btnCancel = itemView.findViewById(R.id.btn_cancel_request);
        }
    }
}
