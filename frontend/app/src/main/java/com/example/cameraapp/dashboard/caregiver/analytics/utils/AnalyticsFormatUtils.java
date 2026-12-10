package com.example.cameraapp.dashboard.caregiver.analytics.utils;

import com.example.cameraapp.network.caregiver.analytics.PatientReportsResponse.DailyReportItem;
import com.example.cameraapp.network.caregiver.analytics.PatientTrendsResponse.TrendPoint;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Pure Java formatting, date/age calculation, and trend aggregation helpers
 * for the Individual Patient Analytics dashboard.
 */
public final class AnalyticsFormatUtils {

    private static final DateTimeFormatter READABLE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);
    private static final DateTimeFormatter SHORT_MONTH_DAY_FORMAT =
            DateTimeFormatter.ofPattern("MMM d", Locale.US);
    private static final DateTimeFormatter SHORT_DATE_WITH_YEAR_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

    private AnalyticsFormatUtils() {
    }

    public static final class TrendAggregates {
        private final int totalSessions;
        private final double averageDurationSeconds;
        private final int totalMistakes;

        public TrendAggregates(int totalSessions, double averageDurationSeconds, int totalMistakes) {
            this.totalSessions = totalSessions;
            this.averageDurationSeconds = averageDurationSeconds;
            this.totalMistakes = totalMistakes;
        }

        public int getTotalSessions() {
            return totalSessions;
        }

        public double getAverageDurationSeconds() {
            return averageDurationSeconds;
        }

        public int getTotalMistakes() {
            return totalMistakes;
        }
    }

    public static LocalDate parseIsoDate(String rawDate) {
        if (rawDate == null) {
            return null;
        }
        String trimmed = rawDate.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            if (trimmed.length() >= 10) {
                return LocalDate.parse(trimmed.substring(0, 10), DateTimeFormatter.ISO_LOCAL_DATE);
            }
            return LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static Integer calculateAge(String dobString, LocalDate today) {
        if (today == null) {
            return null;
        }
        LocalDate dob = parseIsoDate(dobString);
        if (dob == null || dob.isAfter(today)) {
            return null;
        }
        int years = Period.between(dob, today).getYears();
        return years >= 0 ? years : null;
    }

    public static String formatReadableDob(String dobString) {
        LocalDate dob = parseIsoDate(dobString);
        if (dob == null) {
            return "Unavailable";
        }
        return dob.format(READABLE_DATE_FORMAT);
    }

    public static String formatShortDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            return "All Dates";
        }
        if (fromDate.getYear() == toDate.getYear()) {
            return fromDate.format(SHORT_MONTH_DAY_FORMAT)
                    + " – "
                    + toDate.format(SHORT_DATE_WITH_YEAR_FORMAT);
        }
        return fromDate.format(SHORT_DATE_WITH_YEAR_FORMAT)
                + " – "
                + toDate.format(SHORT_DATE_WITH_YEAR_FORMAT);
    }

    public static String formatScore(double score) {
        long rounded = Math.round(score);
        if (rounded < 0) {
            rounded = 0;
        } else if (rounded > 100) {
            rounded = 100;
        }
        return rounded + "/100";
    }

    public static String formatAccuracy(double accuracyPercent) {
        double clamped = Math.max(0.0, Math.min(100.0, accuracyPercent));
        return String.format(Locale.US, "%.1f%%", clamped);
    }

    public static String formatDuration(double durationSeconds) {
        long totalSec = Math.max(0L, Math.round(durationSeconds));
        long minutes = totalSec / 60L;
        long remainingSeconds = totalSec % 60L;
        if (minutes == 0L) {
            return remainingSeconds + " sec";
        }
        if (remainingSeconds == 0L) {
            return minutes + " min";
        }
        return minutes + " min " + remainingSeconds + " sec";
    }

    /**
     * Aggregates multiple trend points into totals and a session-weighted average duration.
     */
    public static TrendAggregates aggregateTrends(List<TrendPoint> trends) {
        if (trends == null || trends.isEmpty()) {
            return new TrendAggregates(0, 0.0, 0);
        }
        int totalSessions = 0;
        int totalMistakes = 0;
        double weightedDurationSum = 0.0;
        double unweightedDurationSum = 0.0;

        for (TrendPoint point : trends) {
            if (point == null) {
                continue;
            }
            int sessions = Math.max(0, point.getTotal_sessions());
            totalSessions += sessions;
            totalMistakes += Math.max(0, point.getTotal_mistakes());
            weightedDurationSum += Math.max(0.0, point.getAverage_duration()) * sessions;
            unweightedDurationSum += Math.max(0.0, point.getAverage_duration());
        }

        double avgDuration;
        if (totalSessions > 0) {
            avgDuration = weightedDurationSum / totalSessions;
        } else {
            avgDuration = unweightedDurationSum / trends.size();
        }
        return new TrendAggregates(totalSessions, avgDuration, totalMistakes);
    }

    public static String formatPeriodLabel(String period, String interval) {
        LocalDate date = parseIsoDate(period);
        if (date == null) {
            return period != null ? period : "";
        }
        String formatted = date.format(SHORT_MONTH_DAY_FORMAT);
        if ("week".equalsIgnoreCase(interval)) {
            return "Wk " + formatted;
        }
        return formatted;
    }

    public static String formatReportDate(DailyReportItem report) {
        if (report == null) {
            return "Date unavailable";
        }
        LocalDate date = parseIsoDate(report.getPeriod_end());
        if (date == null) {
            date = parseIsoDate(report.getGenerated_at());
        }
        if (date == null) {
            date = parseIsoDate(report.getPeriod_start());
        }
        if (date == null) {
            return "Date unavailable";
        }
        return date.format(SHORT_DATE_WITH_YEAR_FORMAT);
    }

    public static String formatTrendStatus(String trend) {
        if (trend == null || trend.trim().isEmpty()) {
            return "Insufficient Data";
        }
        String trimmed = trend.trim();
        if ("INSUFFICIENT_DATA".equalsIgnoreCase(trimmed)) {
            return "Insufficient Data";
        }
        return toTitleWords(trimmed);
    }

    public static String formatCognitiveDomain(String domain, String gameId) {
        if (domain != null && !domain.trim().isEmpty()) {
            return toTitleWords(domain.trim());
        }
        if ("GAME_001".equals(gameId)) {
            return "Visual Memory";
        }
        if ("GAME_002".equals(gameId)) {
            return "Working Memory";
        }
        if ("GAME_003".equals(gameId)) {
            return "Visual Recognition";
        }
        return "Cognitive Domain";
    }

    public static List<DailyReportItem> sortReportsNewestFirst(List<DailyReportItem> reports) {
        if (reports == null || reports.isEmpty()) {
            return Collections.emptyList();
        }
        List<DailyReportItem> sorted = new ArrayList<>(reports);
        sorted.sort((a, b) -> Long.compare(extractReportEpochMillis(b), extractReportEpochMillis(a)));
        return sorted;
    }

    private static long extractReportEpochMillis(DailyReportItem item) {
        if (item == null) {
            return 0L;
        }
        long ts = parseTimestampMillis(item.getGenerated_at());
        if (ts > 0L) {
            return ts;
        }
        ts = parseTimestampMillis(item.getPeriod_end());
        if (ts > 0L) {
            return ts;
        }
        return parseTimestampMillis(item.getPeriod_start());
    }

    private static long parseTimestampMillis(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 0L;
        }
        String trimmed = raw.trim();
        try {
            return Instant.parse(trimmed).toEpochMilli();
        } catch (Exception ignored) {
        }
        try {
            return OffsetDateTime.parse(trimmed).toInstant().toEpochMilli();
        } catch (Exception ignored) {
        }
        LocalDate date = parseIsoDate(trimmed);
        if (date != null) {
            return date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli();
        }
        return 0L;
    }

    private static String toTitleWords(String raw) {
        String normalized = raw.replace('_', ' ').replace('-', ' ').trim();
        if (normalized.isEmpty()) {
            return "";
        }
        String[] parts = normalized.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].toLowerCase(Locale.US);
            if (!part.isEmpty()) {
                sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
                if (i < parts.length - 1) {
                    sb.append(' ');
                }
            }
        }
        return sb.toString();
    }
}
