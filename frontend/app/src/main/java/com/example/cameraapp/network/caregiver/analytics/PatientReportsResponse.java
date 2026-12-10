package com.example.cameraapp.network.caregiver.analytics;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.util.List;

public class PatientReportsResponse {

    private static final Gson GSON = new Gson();

    private String patient_id;
    private int total_reports;
    private List<DailyReportItem> reports;

    public String getPatient_id() {
        return patient_id;
    }

    public int getTotal_reports() {
        return total_reports;
    }

    public List<DailyReportItem> getReports() {
        return reports;
    }

    public static class DailyReportItem {
        private String id;
        private String game_id;
        private String cognitive_domain;
        private String trend;
        private JsonElement summary;
        private String period_start;
        private String period_end;
        private String generated_at;

        private transient ReportSummary parsedSummary;
        private transient boolean summaryParsed = false;

        public String getId() {
            return id;
        }

        public String getGame_id() {
            return game_id;
        }

        public String getCognitive_domain() {
            return cognitive_domain;
        }

        public String getTrend() {
            return trend;
        }

        public JsonElement getSummary() {
            return summary;
        }

        public String getPeriod_start() {
            return period_start;
        }

        public String getPeriod_end() {
            return period_end;
        }

        public String getGenerated_at() {
            return generated_at;
        }

        /**
         * Safely parses {@code summary} whether it arrives as a JSON object or JSON string,
         * handling missing optional keys or malformed content gracefully.
         */
        public ReportSummary getParsedSummary() {
            if (summaryParsed) {
                return parsedSummary;
            }
            summaryParsed = true;
            if (summary == null || summary.isJsonNull()) {
                return null;
            }
            try {
                if (summary.isJsonObject()) {
                    parsedSummary = GSON.fromJson(summary, ReportSummary.class);
                } else if (summary.isJsonPrimitive() && summary.getAsJsonPrimitive().isString()) {
                    String raw = summary.getAsString();
                    if (raw != null && !raw.trim().isEmpty()) {
                        JsonElement nested = JsonParser.parseString(raw);
                        if (nested.isJsonObject()) {
                            parsedSummary = GSON.fromJson(nested, ReportSummary.class);
                        } else {
                            ReportSummary fallback = new ReportSummary();
                            fallback.setObservation(raw);
                            parsedSummary = fallback;
                        }
                    }
                }
            } catch (Exception ignored) {
                parsedSummary = null;
            }
            return parsedSummary;
        }
    }

    public static class ReportSummary {
        private Integer total_sessions;
        private Double average_accuracy;
        private Double average_duration;
        private Integer total_attempts;
        private Integer total_mistakes;
        private List<ReportGameBreakdown> game_breakdown;
        private String observation;

        public Integer getTotal_sessions() {
            return total_sessions;
        }

        public Double getAverage_accuracy() {
            return average_accuracy;
        }

        public Double getAverage_duration() {
            return average_duration;
        }

        public Integer getTotal_attempts() {
            return total_attempts;
        }

        public Integer getTotal_mistakes() {
            return total_mistakes;
        }

        public List<ReportGameBreakdown> getGame_breakdown() {
            return game_breakdown;
        }

        public String getObservation() {
            return observation;
        }

        public void setObservation(String observation) {
            this.observation = observation;
        }
    }

    public static class ReportGameBreakdown {
        private String game_id;
        private Integer total_sessions;
        private Double average_score;
        private Double average_accuracy;
        private Double average_duration;

        public String getGame_id() {
            return game_id;
        }

        public Integer getTotal_sessions() {
            return total_sessions;
        }

        public Double getAverage_score() {
            return average_score;
        }

        public Double getAverage_accuracy() {
            return average_accuracy;
        }

        public Double getAverage_duration() {
            return average_duration;
        }
    }
}
