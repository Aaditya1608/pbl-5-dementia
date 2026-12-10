package com.example.cameraapp.dashboard.caregiver.analytics.utils;

import android.content.Context;
import android.widget.TextView;

import com.example.cameraapp.R;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;

import java.util.Collections;
import java.util.List;

/**
 * Custom MPAndroidChart MarkerView displaying the date and formatted metric value
 * when a caregiver selects a data point on the Accuracy or Score trend chart.
 */
public class AnalyticsChartMarkerView extends MarkerView {

    private final TextView tvDate;
    private final TextView tvValue;
    private final List<String> periodLabels;
    private final boolean isPercentage;

    public AnalyticsChartMarkerView(
            Context context,
            List<String> periodLabels,
            boolean isPercentage
    ) {
        super(context, R.layout.view_chart_marker);
        this.tvDate = findViewById(R.id.tvMarkerDate);
        this.tvValue = findViewById(R.id.tvMarkerValue);
        this.periodLabels = periodLabels != null ? periodLabels : Collections.emptyList();
        this.isPercentage = isPercentage;
    }

    @Override
    public void refreshContent(Entry e, Highlight highlight) {
        int index = Math.round(e.getX());
        String dateText = (index >= 0 && index < periodLabels.size())
                ? periodLabels.get(index)
                : "";
        tvDate.setText(dateText);
        if (isPercentage) {
            tvValue.setText(AnalyticsFormatUtils.formatAccuracy(e.getY()));
        } else {
            tvValue.setText(AnalyticsFormatUtils.formatScore(e.getY()));
        }
        super.refreshContent(e, highlight);
    }

    @Override
    public MPPointF getOffset() {
        return new MPPointF(-(getWidth() / 2f), -getHeight() - 12f);
    }
}
