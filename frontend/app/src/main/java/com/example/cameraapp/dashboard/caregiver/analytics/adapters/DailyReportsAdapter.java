package com.example.cameraapp.dashboard.caregiver.analytics.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.caregiver.analytics.utils.AnalyticsFormatUtils;
import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse.DailyReportItem;
import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse.ReportGameBreakdown;
import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse.ReportSummary;
import com.example.cameraapp.network.gameprogress.GameNameUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Expandable adapter for patient daily reports ordered newest-first.
 * Enforces single-item expansion at any time.
 */
public class DailyReportsAdapter extends RecyclerView.Adapter<DailyReportsAdapter.ReportViewHolder> {

    private final List<DailyReportItem> reports = new ArrayList<>();
    private int expandedPosition = RecyclerView.NO_POSITION;

    public void setReports(List<DailyReportItem> newReports) {
        reports.clear();
        if (newReports != null) {
            reports.addAll(newReports);
        }
        expandedPosition = RecyclerView.NO_POSITION;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_daily_report, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        DailyReportItem report = reports.get(position);
        Context context = holder.itemView.getContext();
        boolean isExpanded = (position == expandedPosition);

        holder.tvDate.setText(AnalyticsFormatUtils.formatReportDate(report));
        holder.tvDomain.setText(AnalyticsFormatUtils.formatCognitiveDomain(
                report.getCognitive_domain(),
                report.getGame_id()
        ));
        holder.tvTrend.setText(AnalyticsFormatUtils.formatTrendStatus(report.getTrend()));

        ReportSummary summary = report.getParsedSummary();
        String observation = summary != null && summary.getObservation() != null
                && !summary.getObservation().trim().isEmpty()
                ? summary.getObservation().trim()
                : null;

        String previewText = buildPreviewText(context, summary, observation);
        holder.tvPreview.setText(previewText);
        holder.tvPreview.setVisibility(isExpanded ? View.GONE : View.VISIBLE);

        holder.layoutExpanded.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        holder.ivChevron.setRotation(isExpanded ? 180f : 0f);

        if (isExpanded) {
            bindExpandedSummary(holder, context, summary, observation);
        }

        holder.itemView.setOnClickListener(v -> {
            int adapterPos = holder.getBindingAdapterPosition();
            if (adapterPos == RecyclerView.NO_POSITION) {
                return;
            }
            int previousExpanded = expandedPosition;
            if (expandedPosition == adapterPos) {
                expandedPosition = RecyclerView.NO_POSITION;
                notifyItemChanged(adapterPos);
            } else {
                expandedPosition = adapterPos;
                if (previousExpanded != RecyclerView.NO_POSITION) {
                    notifyItemChanged(previousExpanded);
                }
                notifyItemChanged(adapterPos);
            }
        });
    }

    private String buildPreviewText(Context context, ReportSummary summary, String observation) {
        if (observation != null) {
            return observation;
        }
        if (summary != null && summary.getTotal_sessions() != null) {
            StringBuilder sb = new StringBuilder();
            sb.append(summary.getTotal_sessions()).append(" session");
            if (summary.getTotal_sessions() != 1) {
                sb.append("s");
            }
            if (summary.getAverage_accuracy() != null) {
                sb.append(" · Accuracy ")
                        .append(AnalyticsFormatUtils.formatAccuracy(summary.getAverage_accuracy()));
            }
            return sb.toString();
        }
        return context.getString(R.string.analytics_report_no_observation);
    }

    private void bindExpandedSummary(
            ReportViewHolder holder,
            Context context,
            ReportSummary summary,
            String observation
    ) {
        String na = context.getString(R.string.analytics_not_available);

        if (summary == null) {
            holder.tvSessions.setText(na);
            holder.tvAccuracy.setText(na);
            holder.tvDuration.setText(na);
            holder.tvAttempts.setText(na);
            holder.tvMistakes.setText(na);
            holder.tvBreakdownHeader.setVisibility(View.GONE);
            holder.containerBreakdown.setVisibility(View.GONE);
            holder.containerBreakdown.removeAllViews();
            holder.tvObservation.setText(context.getString(R.string.analytics_report_no_observation));
            return;
        }

        holder.tvSessions.setText(summary.getTotal_sessions() != null
                ? String.valueOf(summary.getTotal_sessions()) : na);
        holder.tvAccuracy.setText(summary.getAverage_accuracy() != null
                ? AnalyticsFormatUtils.formatAccuracy(summary.getAverage_accuracy()) : na);
        holder.tvDuration.setText(summary.getAverage_duration() != null
                ? AnalyticsFormatUtils.formatDuration(summary.getAverage_duration()) : na);
        holder.tvAttempts.setText(summary.getTotal_attempts() != null
                ? String.valueOf(summary.getTotal_attempts()) : na);
        holder.tvMistakes.setText(summary.getTotal_mistakes() != null
                ? String.valueOf(summary.getTotal_mistakes()) : na);

        holder.containerBreakdown.removeAllViews();
        List<ReportGameBreakdown> breakdownList = summary.getGame_breakdown();
        if (breakdownList != null && !breakdownList.isEmpty()) {
            holder.tvBreakdownHeader.setVisibility(View.VISIBLE);
            holder.containerBreakdown.setVisibility(View.VISIBLE);
            LayoutInflater inflater = LayoutInflater.from(context);
            for (int i = 0; i < breakdownList.size(); i++) {
                ReportGameBreakdown item = breakdownList.get(i);
                if (item == null) {
                    continue;
                }
                View row = inflater.inflate(
                        R.layout.item_report_game_breakdown,
                        holder.containerBreakdown,
                        false
                );
                TextView tvGameName = row.findViewById(R.id.tvBreakdownGameName);
                TextView tvStats = row.findViewById(R.id.tvBreakdownStats);

                String gameName = item.getGame_id() != null
                        ? GameNameUtils.getGameName(item.getGame_id())
                        : na;
                tvGameName.setText(gameName);

                String sessionsStr = item.getTotal_sessions() != null
                        ? String.valueOf(item.getTotal_sessions()) : na;
                String scoreStr = item.getAverage_score() != null
                        ? AnalyticsFormatUtils.formatScore(item.getAverage_score()) : na;
                String accStr = item.getAverage_accuracy() != null
                        ? AnalyticsFormatUtils.formatAccuracy(item.getAverage_accuracy()) : na;
                String durStr = item.getAverage_duration() != null
                        ? AnalyticsFormatUtils.formatDuration(item.getAverage_duration()) : na;

                tvStats.setText("Sessions: " + sessionsStr
                        + " · Score: " + scoreStr
                        + " · Accuracy: " + accStr
                        + " · Avg Duration: " + durStr);

                if (i > 0) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) row.getLayoutParams();
                    lp.topMargin = Math.round(6 * context.getResources().getDisplayMetrics().density);
                    row.setLayoutParams(lp);
                }
                holder.containerBreakdown.addView(row);
            }
        } else {
            holder.tvBreakdownHeader.setVisibility(View.GONE);
            holder.containerBreakdown.setVisibility(View.GONE);
        }

        holder.tvObservation.setText(observation != null
                ? observation
                : context.getString(R.string.analytics_report_no_observation));
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDate;
        final TextView tvDomain;
        final TextView tvTrend;
        final TextView tvPreview;
        final ImageView ivChevron;
        final LinearLayout layoutExpanded;
        final TextView tvSessions;
        final TextView tvAccuracy;
        final TextView tvDuration;
        final TextView tvAttempts;
        final TextView tvMistakes;
        final TextView tvBreakdownHeader;
        final LinearLayout containerBreakdown;
        final TextView tvObservation;

        ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvReportDate);
            tvDomain = itemView.findViewById(R.id.tvReportDomain);
            tvTrend = itemView.findViewById(R.id.tvReportTrend);
            tvPreview = itemView.findViewById(R.id.tvReportPreview);
            ivChevron = itemView.findViewById(R.id.ivReportExpandChevron);
            layoutExpanded = itemView.findViewById(R.id.layoutReportExpanded);
            tvSessions = itemView.findViewById(R.id.tvReportSummarySessions);
            tvAccuracy = itemView.findViewById(R.id.tvReportSummaryAccuracy);
            tvDuration = itemView.findViewById(R.id.tvReportSummaryDuration);
            tvAttempts = itemView.findViewById(R.id.tvReportSummaryAttempts);
            tvMistakes = itemView.findViewById(R.id.tvReportSummaryMistakes);
            tvBreakdownHeader = itemView.findViewById(R.id.tvReportBreakdownHeader);
            containerBreakdown = itemView.findViewById(R.id.containerReportBreakdown);
            tvObservation = itemView.findViewById(R.id.tvReportObservation);
        }
    }
}
