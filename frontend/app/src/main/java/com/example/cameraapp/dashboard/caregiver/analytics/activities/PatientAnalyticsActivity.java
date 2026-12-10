package com.example.cameraapp.dashboard.caregiver.analytics.activities;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.util.Pair;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.cameraapp.MainActivity;
import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.caregiver.analytics.adapters.DailyReportsAdapter;
import com.example.cameraapp.dashboard.caregiver.analytics.utils.AnalyticsChartMarkerView;
import com.example.cameraapp.dashboard.caregiver.analytics.utils.AnalyticsFormatUtils;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.TokenManager;
import com.example.cameraapp.network.caregiver.analytics.PatientGamesAnalyticsResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientGamesAnalyticsResponse.GameAnalyticsItem;
import com.example.cameraapp.network.caregiver.analytics.PatientOverviewResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse.DailyReportItem;
import com.example.cameraapp.network.caregiver.analytics.PatientTrendsResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientTrendsResponse.TrendPoint;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Caregiver Individual Patient Analytics screen displaying:
 * A) Patient information header
 * B) Overview KPI grid
 * C) Progress Trends (MPAndroidChart Accuracy & Score + aggregated stats)
 * D) Game-wise Performance (3 single-expansion game cards)
 * E) Daily Reports (single-expansion newest-first reports)
 */
public class PatientAnalyticsActivity extends AppCompatActivity {

    public static final String EXTRA_PATIENT_ID = "extra_patient_id";
    public static final String EXTRA_PATIENT_NAME = "extra_patient_name";
    public static final String EXTRA_PATIENT_EMAIL = "extra_patient_email";
    public static final String EXTRA_PATIENT_DOB = "extra_patient_dob";

    private static final String INTERVAL_DAY = "day";
    private static final String INTERVAL_WEEK = "week";
    private static final int DEFAULT_RANGE_DAYS = 6; // Today + previous 6 days = 7 days

    private static final String STATE_INTERVAL = "state_interval";
    private static final String STATE_TRENDS_FROM = "state_trends_from";
    private static final String STATE_TRENDS_TO = "state_trends_to";
    private static final String STATE_TRENDS_CUSTOM_RANGE = "state_trends_custom_range";
    private static final String STATE_REPORTS_VIEW_ALL = "state_reports_view_all";
    private static final String STATE_EXPANDED_GAME_INDEX = "state_expanded_game_index";

    private static final List<String> ORDERED_GAME_IDS = Arrays.asList(
            "GAME_001",
            "GAME_002",
            "GAME_003"
    );

    private String patientId;
    private String patientName;
    private String patientEmail;
    private String patientDob;

    private ApiService apiService;
    private boolean handledUnauthorized = false;

    // Filter state
    private String trendsInterval = INTERVAL_DAY;
    private LocalDate trendsFromDate;
    private LocalDate trendsToDate;
    private boolean isCustomTrendsRange = false;
    private boolean reportsViewAll = false;
    private int expandedGameIndex = -1;

    // Refresh tracking across the 4 independent calls
    private int activeRefreshCount = 0;

    // In-flight calls for lifecycle cleanup
    private Call<PatientOverviewResponse> overviewCall;
    private Call<PatientTrendsResponse> trendsCall;
    private Call<PatientGamesAnalyticsResponse> gamesCall;
    private Call<PatientReportsResponse> reportsCall;

    // Views
    private SwipeRefreshLayout swipeRefreshAnalytics;

    // Section B: Overview
    private View layoutOverviewSkeleton;
    private View layoutOverviewError;
    private View layoutOverviewEmpty;
    private View layoutOverviewContent;
    private TextView tvOverviewSessions;
    private TextView tvOverviewAccuracy;
    private TextView tvOverviewScore;
    private TextView tvOverviewDuration;

    // Section C: Trends
    private MaterialButtonToggleGroup toggleTrendsInterval;
    private TextView tvTrendsDateRange;
    private MaterialButton btnResetTrendsRange;
    private View layoutTrendsSkeleton;
    private View layoutTrendsError;
    private View layoutTrendsEmpty;
    private View layoutTrendsContent;
    private LineChart chartAccuracy;
    private LineChart chartScore;
    private TextView tvTrendsSessions;
    private TextView tvTrendsAvgDuration;
    private TextView tvTrendsMistakes;

    // Section D: Game-wise Performance
    private View layoutGamesSkeleton;
    private View layoutGamesError;
    private View layoutGamesEmpty;
    private LinearLayout containerGamePerformance;
    private final List<GameCardHolder> gameCardHolders = new ArrayList<>();

    // Section E: Daily Reports
    private MaterialButtonToggleGroup toggleReportsFilter;
    private View layoutReportsSkeleton;
    private View layoutReportsError;
    private View layoutReportsEmpty;
    private RecyclerView rvDailyReports;
    private DailyReportsAdapter reportsAdapter;

    private final List<ObjectAnimator> skeletonAnimators = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_patient_analytics);

        applyWindowInsets();
        readIntentExtras();

        if (patientId == null || patientId.trim().isEmpty()) {
            Toast.makeText(this, "Patient information unavailable.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        restoreFilterState(savedInstanceState);
        apiService = RetrofitClient.getApiService(getApplicationContext());

        bindViews();
        populatePatientHeader();
        setupListeners();
        setupCharts();
        loadAllSections(false);
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.analyticsRoot);
        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    initialLeft + systemBars.left,
                    initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + systemBars.bottom
            );
            return insets;
        });
    }

    private void readIntentExtras() {
        Intent intent = getIntent();
        patientId = intent.getStringExtra(EXTRA_PATIENT_ID);
        patientName = intent.getStringExtra(EXTRA_PATIENT_NAME);
        patientEmail = intent.getStringExtra(EXTRA_PATIENT_EMAIL);
        patientDob = intent.getStringExtra(EXTRA_PATIENT_DOB);
    }

    private void restoreFilterState(Bundle savedInstanceState) {
        LocalDate today = LocalDate.now();
        trendsToDate = today;
        trendsFromDate = today.minusDays(DEFAULT_RANGE_DAYS);

        if (savedInstanceState != null) {
            trendsInterval = savedInstanceState.getString(STATE_INTERVAL, INTERVAL_DAY);
            isCustomTrendsRange = savedInstanceState.getBoolean(STATE_TRENDS_CUSTOM_RANGE, false);
            reportsViewAll = savedInstanceState.getBoolean(STATE_REPORTS_VIEW_ALL, false);
            expandedGameIndex = savedInstanceState.getInt(STATE_EXPANDED_GAME_INDEX, -1);

            LocalDate restoredFrom = AnalyticsFormatUtils.parseIsoDate(
                    savedInstanceState.getString(STATE_TRENDS_FROM)
            );
            LocalDate restoredTo = AnalyticsFormatUtils.parseIsoDate(
                    savedInstanceState.getString(STATE_TRENDS_TO)
            );
            if (restoredFrom != null && restoredTo != null && !restoredFrom.isAfter(restoredTo)) {
                trendsFromDate = restoredFrom;
                trendsToDate = restoredTo;
            }
        }
    }

    private void bindViews() {
        swipeRefreshAnalytics = findViewById(R.id.swipeRefreshAnalytics);

        // Overview
        layoutOverviewSkeleton = findViewById(R.id.layoutOverviewSkeleton);
        layoutOverviewError = findViewById(R.id.layoutOverviewError);
        layoutOverviewEmpty = findViewById(R.id.layoutOverviewEmpty);
        layoutOverviewContent = findViewById(R.id.layoutOverviewContent);
        tvOverviewSessions = findViewById(R.id.tvOverviewSessions);
        tvOverviewAccuracy = findViewById(R.id.tvOverviewAccuracy);
        tvOverviewScore = findViewById(R.id.tvOverviewScore);
        tvOverviewDuration = findViewById(R.id.tvOverviewDuration);

        // Trends
        toggleTrendsInterval = findViewById(R.id.toggleTrendsInterval);
        tvTrendsDateRange = findViewById(R.id.tvTrendsDateRange);
        btnResetTrendsRange = findViewById(R.id.btnResetTrendsRange);
        layoutTrendsSkeleton = findViewById(R.id.layoutTrendsSkeleton);
        layoutTrendsError = findViewById(R.id.layoutTrendsError);
        layoutTrendsEmpty = findViewById(R.id.layoutTrendsEmpty);
        layoutTrendsContent = findViewById(R.id.layoutTrendsContent);
        chartAccuracy = findViewById(R.id.chartAccuracy);
        chartScore = findViewById(R.id.chartScore);
        tvTrendsSessions = findViewById(R.id.tvTrendsSessions);
        tvTrendsAvgDuration = findViewById(R.id.tvTrendsAvgDuration);
        tvTrendsMistakes = findViewById(R.id.tvTrendsMistakes);

        // Games
        layoutGamesSkeleton = findViewById(R.id.layoutGamesSkeleton);
        layoutGamesError = findViewById(R.id.layoutGamesError);
        layoutGamesEmpty = findViewById(R.id.layoutGamesEmpty);
        containerGamePerformance = findViewById(R.id.containerGamePerformance);

        // Reports
        toggleReportsFilter = findViewById(R.id.toggleReportsFilter);
        layoutReportsSkeleton = findViewById(R.id.layoutReportsSkeleton);
        layoutReportsError = findViewById(R.id.layoutReportsError);
        layoutReportsEmpty = findViewById(R.id.layoutReportsEmpty);
        rvDailyReports = findViewById(R.id.rvDailyReports);

        rvDailyReports.setLayoutManager(new LinearLayoutManager(this));
        reportsAdapter = new DailyReportsAdapter();
        rvDailyReports.setAdapter(reportsAdapter);

        // Sync toggle button visual states with restored state
        toggleTrendsInterval.check(INTERVAL_WEEK.equals(trendsInterval)
                ? R.id.btnTrendsWeekly
                : R.id.btnTrendsDaily);
        toggleReportsFilter.check(reportsViewAll
                ? R.id.btnReportsViewAll
                : R.id.btnReportsLast7Days);
        updateTrendsRangeHeader();

        attachSkeletonPulse(layoutOverviewSkeleton);
        attachSkeletonPulse(layoutTrendsSkeleton);
        attachSkeletonPulse(layoutGamesSkeleton);
        attachSkeletonPulse(layoutReportsSkeleton);
    }

    private void attachSkeletonPulse(View skeletonView) {
        ObjectAnimator pulse = ObjectAnimator.ofFloat(skeletonView, View.ALPHA, 1.0f, 0.45f);
        pulse.setDuration(750L);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.start();
        skeletonAnimators.add(pulse);
    }

    private void populatePatientHeader() {
        TextView tvName = findViewById(R.id.tvAnalyticsPatientName);
        TextView tvAge = findViewById(R.id.tvAnalyticsPatientAge);
        TextView tvDob = findViewById(R.id.tvAnalyticsPatientDob);
        TextView tvEmail = findViewById(R.id.tvAnalyticsPatientEmail);

        tvName.setText(patientName != null && !patientName.trim().isEmpty()
                ? patientName.trim()
                : "Patient");

        Integer age = AnalyticsFormatUtils.calculateAge(patientDob, LocalDate.now());
        if (age != null) {
            tvAge.setText(getString(R.string.analytics_age_format, age));
        } else {
            tvAge.setText(R.string.analytics_age_unavailable);
        }

        String readableDob = AnalyticsFormatUtils.formatReadableDob(patientDob);
        if ("Unavailable".equals(readableDob)) {
            tvDob.setText(R.string.analytics_dob_unavailable);
        } else {
            tvDob.setText(getString(R.string.analytics_dob_format, readableDob));
        }

        tvEmail.setText(patientEmail != null && !patientEmail.trim().isEmpty()
                ? patientEmail.trim()
                : getString(R.string.analytics_email_unavailable));
    }

    private void setupListeners() {
        ImageButton btnBack = findViewById(R.id.btnAnalyticsBack);
        btnBack.setOnClickListener(v -> finish());

        swipeRefreshAnalytics.setColorSchemeColors(
                ContextCompat.getColor(this, R.color.memory_text_primary)
        );
        swipeRefreshAnalytics.setOnRefreshListener(() -> loadAllSections(true));

        findViewById(R.id.btnRetryOverview).setOnClickListener(v -> loadOverview(false));
        findViewById(R.id.btnRetryTrends).setOnClickListener(v -> loadTrends(false));
        findViewById(R.id.btnRetryGames).setOnClickListener(v -> loadGamesAnalytics(false));
        findViewById(R.id.btnRetryReports).setOnClickListener(v -> loadReports(false));

        toggleTrendsInterval.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            String newInterval = (checkedId == R.id.btnTrendsWeekly) ? INTERVAL_WEEK : INTERVAL_DAY;
            if (!newInterval.equals(trendsInterval)) {
                trendsInterval = newInterval;
                loadTrends(false);
            }
        });

        findViewById(R.id.btnSelectTrendsRange).setOnClickListener(v -> openDateRangePicker());
        btnResetTrendsRange.setOnClickListener(v -> {
            LocalDate today = LocalDate.now();
            trendsToDate = today;
            trendsFromDate = today.minusDays(DEFAULT_RANGE_DAYS);
            isCustomTrendsRange = false;
            updateTrendsRangeHeader();
            loadTrends(false);
        });

        toggleReportsFilter.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            boolean newViewAll = (checkedId == R.id.btnReportsViewAll);
            if (newViewAll != reportsViewAll) {
                reportsViewAll = newViewAll;
                loadReports(false);
            }
        });
    }

    private void updateTrendsRangeHeader() {
        tvTrendsDateRange.setText(
                AnalyticsFormatUtils.formatShortDateRange(trendsFromDate, trendsToDate)
        );
        btnResetTrendsRange.setVisibility(isCustomTrendsRange ? View.VISIBLE : View.GONE);
    }

    private void openDateRangePicker() {
        long startMillis = trendsFromDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        long endMillis = trendsToDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();

        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointBackward.now())
                .build();

        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Select Date Range")
                .setSelection(new Pair<>(startMillis, endMillis))
                .setCalendarConstraints(constraints)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection == null || selection.first == null || selection.second == null) {
                return;
            }
            LocalDate pickedFrom = Instant.ofEpochMilli(selection.first)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate();
            LocalDate pickedTo = Instant.ofEpochMilli(selection.second)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate();
            if (pickedFrom.isAfter(pickedTo)) {
                LocalDate tmp = pickedFrom;
                pickedFrom = pickedTo;
                pickedTo = tmp;
            }
            trendsFromDate = pickedFrom;
            trendsToDate = pickedTo;
            isCustomTrendsRange = true;
            updateTrendsRangeHeader();
            loadTrends(false);
        });

        picker.show(getSupportFragmentManager(), "TRENDS_DATE_RANGE_PICKER");
    }

    private void setupCharts() {
        configureBaseLineChart(chartAccuracy, true);
        configureBaseLineChart(chartScore, false);
    }

    private void configureBaseLineChart(LineChart chart, boolean isAccuracy) {
        int secondaryText = ContextCompat.getColor(this, R.color.memory_text_secondary);
        int gridColor = ContextCompat.getColor(this, R.color.memory_divider);

        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setNoDataText(getString(R.string.analytics_trends_empty));
        chart.setNoDataTextColor(secondaryText);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleXEnabled(false);
        chart.setScaleYEnabled(false);
        chart.setPinchZoom(false);
        chart.setExtraBottomOffset(10f);
        chart.setExtraTopOffset(10f);
        chart.setExtraRightOffset(12f);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(true);
        xAxis.setAxisLineColor(gridColor);
        xAxis.setTextColor(secondaryText);
        xAxis.setTextSize(11f);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);
        xAxis.setAvoidFirstLastClipping(true);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(100f);
        leftAxis.setLabelCount(5, true);
        leftAxis.setTextColor(secondaryText);
        leftAxis.setTextSize(11f);
        leftAxis.setDrawAxisLine(false);
        leftAxis.setGridColor(gridColor);
        leftAxis.enableGridDashedLine(8f, 6f, 0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int rounded = Math.round(value);
                return isAccuracy ? (rounded + "%") : String.valueOf(rounded);
            }
        });

        chart.getAxisRight().setEnabled(false);
    }

    private void loadAllSections(boolean fromSwipeRefresh) {
        if (fromSwipeRefresh) {
            activeRefreshCount = 4;
        }
        loadOverview(fromSwipeRefresh);
        loadTrends(fromSwipeRefresh);
        loadGamesAnalytics(fromSwipeRefresh);
        loadReports(fromSwipeRefresh);
    }

    private void markRefreshSectionComplete(boolean fromSwipeRefresh) {
        if (!fromSwipeRefresh) {
            return;
        }
        activeRefreshCount = Math.max(0, activeRefreshCount - 1);
        if (activeRefreshCount == 0 && swipeRefreshAnalytics != null) {
            swipeRefreshAnalytics.setRefreshing(false);
        }
    }

    private void loadOverview(boolean fromSwipeRefresh) {
        if (overviewCall != null) {
            overviewCall.cancel();
        }
        setOverviewState(SectionState.LOADING);

        overviewCall = apiService.getPatientAnalyticsOverview(patientId);
        overviewCall.enqueue(new Callback<PatientOverviewResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<PatientOverviewResponse> call,
                    @NonNull Response<PatientOverviewResponse> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);

                if (response.code() == 401) {
                    handleUnauthorized();
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    PatientOverviewResponse data = response.body();
                    if (data.getTotal_games_played() <= 0) {
                        setOverviewState(SectionState.EMPTY);
                    } else {
                        tvOverviewSessions.setText(String.valueOf(data.getTotal_games_played()));
                        tvOverviewAccuracy.setText(
                                AnalyticsFormatUtils.formatAccuracy(data.getAverage_accuracy())
                        );
                        tvOverviewScore.setText(
                                AnalyticsFormatUtils.formatScore(data.getAverage_score())
                        );
                        tvOverviewDuration.setText(
                                AnalyticsFormatUtils.formatDuration(data.getAverage_duration())
                        );
                        setOverviewState(SectionState.CONTENT);
                    }
                } else {
                    setOverviewState(SectionState.ERROR);
                }
            }

            @Override
            public void onFailure(@NonNull Call<PatientOverviewResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);
                setOverviewState(SectionState.ERROR);
            }
        });
    }

    private void loadTrends(boolean fromSwipeRefresh) {
        if (trendsCall != null) {
            trendsCall.cancel();
        }
        setTrendsState(SectionState.LOADING);

        String fromStr = trendsFromDate.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String toStr = trendsToDate.format(DateTimeFormatter.ISO_LOCAL_DATE);

        trendsCall = apiService.getPatientAnalyticsTrends(
                patientId,
                trendsInterval,
                fromStr,
                toStr
        );
        trendsCall.enqueue(new Callback<PatientTrendsResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<PatientTrendsResponse> call,
                    @NonNull Response<PatientTrendsResponse> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);

                if (response.code() == 401) {
                    handleUnauthorized();
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    List<TrendPoint> points = response.body().getTrends();
                    String effectiveInterval = response.body().getInterval() != null
                            ? response.body().getInterval()
                            : trendsInterval;
                    AnalyticsFormatUtils.TrendAggregates agg =
                            AnalyticsFormatUtils.aggregateTrends(points);

                    if (points == null || points.isEmpty() || agg.getTotalSessions() <= 0) {
                        chartAccuracy.clear();
                        chartScore.clear();
                        setTrendsState(SectionState.EMPTY);
                    } else {
                        renderTrendCharts(points, effectiveInterval);
                        tvTrendsSessions.setText(String.valueOf(agg.getTotalSessions()));
                        tvTrendsAvgDuration.setText(
                                AnalyticsFormatUtils.formatDuration(agg.getAverageDurationSeconds())
                        );
                        tvTrendsMistakes.setText(String.valueOf(agg.getTotalMistakes()));
                        setTrendsState(SectionState.CONTENT);
                    }
                } else {
                    setTrendsState(SectionState.ERROR);
                }
            }

            @Override
            public void onFailure(@NonNull Call<PatientTrendsResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);
                setTrendsState(SectionState.ERROR);
            }
        });
    }

    private void renderTrendCharts(List<TrendPoint> points, String interval) {
        List<Entry> accuracyEntries = new ArrayList<>(points.size());
        List<Entry> scoreEntries = new ArrayList<>(points.size());
        List<String> xLabels = new ArrayList<>(points.size());

        for (int i = 0; i < points.size(); i++) {
            TrendPoint point = points.get(i);
            float acc = (float) Math.max(0.0, Math.min(100.0, point.getAverage_accuracy()));
            float scr = (float) Math.max(0.0, Math.min(100.0, point.getAverage_score()));
            accuracyEntries.add(new Entry(i, acc));
            scoreEntries.add(new Entry(i, scr));
            xLabels.add(AnalyticsFormatUtils.formatPeriodLabel(point.getPeriod(), interval));
        }

        applyLineData(
                chartAccuracy,
                accuracyEntries,
                xLabels,
                ContextCompat.getColor(this, R.color.analytics_chart_accuracy_line),
                ContextCompat.getColor(this, R.color.analytics_chart_accuracy_fill),
                true
        );

        applyLineData(
                chartScore,
                scoreEntries,
                xLabels,
                ContextCompat.getColor(this, R.color.analytics_chart_score_line),
                ContextCompat.getColor(this, R.color.analytics_chart_score_fill),
                false
        );
    }

    private void applyLineData(
            LineChart chart,
            List<Entry> entries,
            List<String> xLabels,
            int lineColor,
            int fillColor,
            boolean isPercentage
    ) {
        LineDataSet dataSet = new LineDataSet(entries, "");
        dataSet.setColor(lineColor);
        dataSet.setCircleColor(lineColor);
        dataSet.setCircleHoleColor(Color.WHITE);
        dataSet.setLineWidth(2.6f);
        dataSet.setCircleRadius(4.5f);
        dataSet.setCircleHoleRadius(2.2f);
        dataSet.setDrawValues(false);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(fillColor);
        dataSet.setHighLightColor(lineColor);
        dataSet.setMode(entries.size() >= 3
                ? LineDataSet.Mode.HORIZONTAL_BEZIER
                : LineDataSet.Mode.LINEAR);

        XAxis xAxis = chart.getXAxis();
        xAxis.setLabelCount(Math.min(xLabels.size(), 5), false);
        xAxis.setAxisMinimum(-0.2f);
        xAxis.setAxisMaximum(Math.max(0f, xLabels.size() - 1f) + 0.2f);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int idx = Math.round(value);
                if (idx >= 0 && idx < xLabels.size()) {
                    return xLabels.get(idx);
                }
                return "";
            }
        });

        AnalyticsChartMarkerView markerView = new AnalyticsChartMarkerView(
                this,
                xLabels,
                isPercentage
        );
        markerView.setChartView(chart);
        chart.setMarker(markerView);

        chart.highlightValues(null);
        chart.setData(new LineData(dataSet));
        chart.animateX(350);
    }

    private void loadGamesAnalytics(boolean fromSwipeRefresh) {
        if (gamesCall != null) {
            gamesCall.cancel();
        }
        setGamesState(SectionState.LOADING);

        gamesCall = apiService.getPatientAnalyticsGames(patientId);
        gamesCall.enqueue(new Callback<PatientGamesAnalyticsResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<PatientGamesAnalyticsResponse> call,
                    @NonNull Response<PatientGamesAnalyticsResponse> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);

                if (response.code() == 401) {
                    handleUnauthorized();
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    List<GameAnalyticsItem> items = response.body().getGames();
                    Map<String, GameAnalyticsItem> byGameId = new HashMap<>();
                    boolean hasAnySessions = false;
                    if (items != null) {
                        for (GameAnalyticsItem item : items) {
                            if (item != null && item.getGame_id() != null) {
                                byGameId.put(item.getGame_id(), item);
                                if (item.getTotal_sessions() > 0) {
                                    hasAnySessions = true;
                                }
                            }
                        }
                    }

                    if (!hasAnySessions && byGameId.isEmpty()) {
                        setGamesState(SectionState.EMPTY);
                    } else {
                        renderGamePerformanceCards(byGameId);
                        setGamesState(SectionState.CONTENT);
                    }
                } else {
                    setGamesState(SectionState.ERROR);
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<PatientGamesAnalyticsResponse> call,
                    @NonNull Throwable t
            ) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);
                setGamesState(SectionState.ERROR);
            }
        });
    }

    private void renderGamePerformanceCards(Map<String, GameAnalyticsItem> byGameId) {
        containerGamePerformance.removeAllViews();
        gameCardHolders.clear();

        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < ORDERED_GAME_IDS.size(); i++) {
            final int index = i;
            String gameId = ORDERED_GAME_IDS.get(i);
            GameAnalyticsItem stats = byGameId.get(gameId);

            View cardView = inflater.inflate(
                    R.layout.item_game_performance,
                    containerGamePerformance,
                    false
            );
            GameCardHolder holder = new GameCardHolder(cardView);
            gameCardHolders.add(holder);

            holder.tvGameName.setText(resolveGameDisplayName(gameId));

            if (stats == null || stats.getTotal_sessions() <= 0) {
                holder.tvEmpty.setVisibility(View.VISIBLE);
                holder.layoutMetrics.setVisibility(View.GONE);
            } else {
                holder.tvEmpty.setVisibility(View.GONE);
                holder.layoutMetrics.setVisibility(View.VISIBLE);
                holder.tvSessions.setText(String.valueOf(stats.getTotal_sessions()));
                holder.tvScore.setText(AnalyticsFormatUtils.formatScore(stats.getAverage_score()));
                holder.tvAccuracy.setText(
                        AnalyticsFormatUtils.formatAccuracy(stats.getAverage_accuracy())
                );
                holder.tvDuration.setText(
                        AnalyticsFormatUtils.formatDuration(stats.getAverage_duration())
                );
                holder.tvAttempts.setText(String.valueOf(stats.getTotal_attempts()));
                holder.tvMistakes.setText(String.valueOf(stats.getTotal_mistakes()));
            }

            applyGameCardExpansion(holder, index == expandedGameIndex);

            cardView.setOnClickListener(v -> {
                if (expandedGameIndex == index) {
                    expandedGameIndex = -1;
                } else {
                    expandedGameIndex = index;
                }
                for (int j = 0; j < gameCardHolders.size(); j++) {
                    applyGameCardExpansion(gameCardHolders.get(j), j == expandedGameIndex);
                }
            });

            containerGamePerformance.addView(cardView);
        }
    }

    private String resolveGameDisplayName(String gameId) {
        if ("GAME_001".equals(gameId)) {
            return "Memory Match";
        }
        if ("GAME_002".equals(gameId)) {
            return "Sequence Memory";
        }
        if ("GAME_003".equals(gameId)) {
            return "Object Recognition";
        }
        return gameId;
    }

    private void applyGameCardExpansion(GameCardHolder holder, boolean expanded) {
        holder.layoutExpanded.setVisibility(expanded ? View.VISIBLE : View.GONE);
        holder.ivChevron.setRotation(expanded ? 180f : 0f);
    }

    private void loadReports(boolean fromSwipeRefresh) {
        if (reportsCall != null) {
            reportsCall.cancel();
        }
        setReportsState(SectionState.LOADING);

        String fromDate = null;
        String toDate = null;
        if (!reportsViewAll) {
            LocalDate today = LocalDate.now();
            toDate = today.format(DateTimeFormatter.ISO_LOCAL_DATE);
            fromDate = today.minusDays(DEFAULT_RANGE_DAYS).format(DateTimeFormatter.ISO_LOCAL_DATE);
        }

        reportsCall = apiService.getPatientAnalyticsReports(patientId, fromDate, toDate);
        reportsCall.enqueue(new Callback<PatientReportsResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<PatientReportsResponse> call,
                    @NonNull Response<PatientReportsResponse> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);

                if (response.code() == 401) {
                    handleUnauthorized();
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    List<DailyReportItem> rawReports = response.body().getReports();
                    List<DailyReportItem> sorted =
                            AnalyticsFormatUtils.sortReportsNewestFirst(rawReports);
                    if (sorted.isEmpty()) {
                        reportsAdapter.setReports(null);
                        setReportsState(SectionState.EMPTY);
                    } else {
                        reportsAdapter.setReports(sorted);
                        setReportsState(SectionState.CONTENT);
                    }
                } else {
                    setReportsState(SectionState.ERROR);
                }
            }

            @Override
            public void onFailure(@NonNull Call<PatientReportsResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }
                markRefreshSectionComplete(fromSwipeRefresh);
                setReportsState(SectionState.ERROR);
            }
        });
    }

    private void handleUnauthorized() {
        if (handledUnauthorized) {
            return;
        }
        handledUnauthorized = true;
        TokenManager.clear(getApplicationContext());
        Toast.makeText(
                this,
                R.string.analytics_session_expired,
                Toast.LENGTH_LONG
        ).show();
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setOverviewState(SectionState state) {
        layoutOverviewSkeleton.setVisibility(state == SectionState.LOADING ? View.VISIBLE : View.GONE);
        layoutOverviewError.setVisibility(state == SectionState.ERROR ? View.VISIBLE : View.GONE);
        layoutOverviewEmpty.setVisibility(state == SectionState.EMPTY ? View.VISIBLE : View.GONE);
        layoutOverviewContent.setVisibility(state == SectionState.CONTENT ? View.VISIBLE : View.GONE);
    }

    private void setTrendsState(SectionState state) {
        layoutTrendsSkeleton.setVisibility(state == SectionState.LOADING ? View.VISIBLE : View.GONE);
        layoutTrendsError.setVisibility(state == SectionState.ERROR ? View.VISIBLE : View.GONE);
        layoutTrendsEmpty.setVisibility(state == SectionState.EMPTY ? View.VISIBLE : View.GONE);
        layoutTrendsContent.setVisibility(state == SectionState.CONTENT ? View.VISIBLE : View.GONE);
    }

    private void setGamesState(SectionState state) {
        layoutGamesSkeleton.setVisibility(state == SectionState.LOADING ? View.VISIBLE : View.GONE);
        layoutGamesError.setVisibility(state == SectionState.ERROR ? View.VISIBLE : View.GONE);
        layoutGamesEmpty.setVisibility(state == SectionState.EMPTY ? View.VISIBLE : View.GONE);
        containerGamePerformance.setVisibility(state == SectionState.CONTENT ? View.VISIBLE : View.GONE);
    }

    private void setReportsState(SectionState state) {
        layoutReportsSkeleton.setVisibility(state == SectionState.LOADING ? View.VISIBLE : View.GONE);
        layoutReportsError.setVisibility(state == SectionState.ERROR ? View.VISIBLE : View.GONE);
        layoutReportsEmpty.setVisibility(state == SectionState.EMPTY ? View.VISIBLE : View.GONE);
        rvDailyReports.setVisibility(state == SectionState.CONTENT ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_INTERVAL, trendsInterval);
        outState.putString(STATE_TRENDS_FROM, trendsFromDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
        outState.putString(STATE_TRENDS_TO, trendsToDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
        outState.putBoolean(STATE_TRENDS_CUSTOM_RANGE, isCustomTrendsRange);
        outState.putBoolean(STATE_REPORTS_VIEW_ALL, reportsViewAll);
        outState.putInt(STATE_EXPANDED_GAME_INDEX, expandedGameIndex);
    }

    @Override
    protected void onDestroy() {
        if (overviewCall != null) {
            overviewCall.cancel();
        }
        if (trendsCall != null) {
            trendsCall.cancel();
        }
        if (gamesCall != null) {
            gamesCall.cancel();
        }
        if (reportsCall != null) {
            reportsCall.cancel();
        }
        for (ObjectAnimator animator : skeletonAnimators) {
            animator.cancel();
        }
        skeletonAnimators.clear();
        super.onDestroy();
    }

    private enum SectionState {
        LOADING,
        ERROR,
        EMPTY,
        CONTENT
    }

    private static final class GameCardHolder {
        final TextView tvGameName;
        final ImageView ivChevron;
        final View layoutExpanded;
        final View tvEmpty;
        final View layoutMetrics;
        final TextView tvSessions;
        final TextView tvScore;
        final TextView tvAccuracy;
        final TextView tvDuration;
        final TextView tvAttempts;
        final TextView tvMistakes;

        GameCardHolder(View cardView) {
            tvGameName = cardView.findViewById(R.id.tvGamePerfName);
            ivChevron = cardView.findViewById(R.id.ivGamePerfChevron);
            layoutExpanded = cardView.findViewById(R.id.layoutGamePerfExpanded);
            tvEmpty = cardView.findViewById(R.id.tvGamePerfEmpty);
            layoutMetrics = cardView.findViewById(R.id.layoutGamePerfMetrics);
            tvSessions = cardView.findViewById(R.id.tvGamePerfSessions);
            tvScore = cardView.findViewById(R.id.tvGamePerfScore);
            tvAccuracy = cardView.findViewById(R.id.tvGamePerfAccuracy);
            tvDuration = cardView.findViewById(R.id.tvGamePerfDuration);
            tvAttempts = cardView.findViewById(R.id.tvGamePerfAttempts);
            tvMistakes = cardView.findViewById(R.id.tvGamePerfMistakes);
        }
    }
}
