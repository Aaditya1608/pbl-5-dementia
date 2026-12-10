package com.example.cameraapp.dashboard.caregiver.analytics.utils;

import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse;
import com.example.cameraapp.network.caregiver.analytics.PatientTrendsResponse.TrendPoint;
import com.google.gson.Gson;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class AnalyticsFormatUtilsTest {

    @Test
    public void calculateAgeHandlesValidMissingAndFutureDob() {
        LocalDate today = LocalDate.of(2026, 12, 9);
        assertEquals(Integer.valueOf(71), AnalyticsFormatUtils.calculateAge("1955-04-12", today));
        assertEquals(Integer.valueOf(70), AnalyticsFormatUtils.calculateAge("1955-12-20", today));
        assertEquals(Integer.valueOf(60), AnalyticsFormatUtils.calculateAge("1966-12-09T00:00:00Z", today));
        assertNull(AnalyticsFormatUtils.calculateAge(null, today));
        assertNull(AnalyticsFormatUtils.calculateAge("", today));
        assertNull(AnalyticsFormatUtils.calculateAge("not-a-date", today));
        assertNull(AnalyticsFormatUtils.calculateAge("2030-01-01", today));
    }

    @Test
    public void formatsScoreAccuracyAndDurationCorrectly() {
        assertEquals("85/100", AnalyticsFormatUtils.formatScore(85.2));
        assertEquals("100/100", AnalyticsFormatUtils.formatScore(100.0));
        assertEquals("0/100", AnalyticsFormatUtils.formatScore(-4.0));

        // Accuracy must NOT be multiplied by 100 again
        assertEquals("67.8%", AnalyticsFormatUtils.formatAccuracy(67.8));
        assertEquals("100.0%", AnalyticsFormatUtils.formatAccuracy(100.0));

        assertEquals("45 sec", AnalyticsFormatUtils.formatDuration(45.0));
        assertEquals("2 min", AnalyticsFormatUtils.formatDuration(120.0));
        assertEquals("2 min 15 sec", AnalyticsFormatUtils.formatDuration(135.4));
    }

    @Test
    public void aggregateTrendsComputesWeightedDurationAndTotals() {
        List<TrendPoint> points = Arrays.asList(
                new TrendPoint("2026-12-01", 2, 80.0, 75.0, 60.0, 3),
                new TrendPoint("2026-12-02", 4, 90.0, 90.0, 90.0, 1)
        );
        AnalyticsFormatUtils.TrendAggregates agg = AnalyticsFormatUtils.aggregateTrends(points);
        assertEquals(6, agg.getTotalSessions());
        assertEquals(4, agg.getTotalMistakes());
        // Weighted duration: (2*60 + 4*90) / 6 = 480 / 6 = 80.0
        assertEquals(80.0, agg.getAverageDurationSeconds(), 0.001);

        AnalyticsFormatUtils.TrendAggregates empty = AnalyticsFormatUtils.aggregateTrends(Collections.emptyList());
        assertEquals(0, empty.getTotalSessions());
        assertEquals(0.0, empty.getAverageDurationSeconds(), 0.001);
        assertEquals(0, empty.getTotalMistakes());
    }

    @Test
    public void trendStatusDisplaysInsufficientDataNeutrally() {
        assertEquals("Insufficient Data", AnalyticsFormatUtils.formatTrendStatus("INSUFFICIENT_DATA"));
        assertEquals("Insufficient Data", AnalyticsFormatUtils.formatTrendStatus(null));
        assertEquals("Insufficient Data", AnalyticsFormatUtils.formatTrendStatus(""));
    }

    @Test
    public void reportSummaryParsesMissingOptionalKeysAndSortsNewestFirst() {
        Gson gson = new Gson();
        String json = "{"
                + "\"reports\":["
                + "  {\"id\":\"1\",\"game_id\":\"GAME_001\",\"trend\":\"INSUFFICIENT_DATA\",\"period_end\":\"2026-12-05\",\"generated_at\":\"2026-12-05T10:00:00Z\",\"summary\":{\"total_sessions\":2,\"observation\":\"Steady effort.\"}},"
                + "  {\"id\":\"2\",\"game_id\":\"GAME_002\",\"trend\":\"INSUFFICIENT_DATA\",\"period_end\":\"2026-12-08\",\"generated_at\":\"2026-12-08T10:00:00Z\",\"summary\":{\"total_sessions\":3,\"average_accuracy\":82.5,\"game_breakdown\":[{\"game_id\":\"GAME_002\",\"total_sessions\":3,\"average_score\":90.0,\"average_accuracy\":82.5,\"average_duration\":75.0}]}}"
                + "]}";
        PatientReportsResponse response = gson.fromJson(json, PatientReportsResponse.class);
        List<PatientReportsResponse.DailyReportItem> sorted =
                AnalyticsFormatUtils.sortReportsNewestFirst(response.getReports());

        assertEquals(2, sorted.size());
        assertEquals("2", sorted.get(0).getId());
        assertEquals("1", sorted.get(1).getId());

        PatientReportsResponse.ReportSummary newestSummary = sorted.get(0).getParsedSummary();
        assertNotNull(newestSummary);
        assertEquals(Integer.valueOf(3), newestSummary.getTotal_sessions());
        assertNull(newestSummary.getObservation());
        assertNotNull(newestSummary.getGame_breakdown());
        assertEquals(1, newestSummary.getGame_breakdown().size());

        PatientReportsResponse.ReportSummary olderSummary = sorted.get(1).getParsedSummary();
        assertNotNull(olderSummary);
        assertEquals("Steady effort.", olderSummary.getObservation());
        assertNull(olderSummary.getAverage_accuracy());
    }
}
