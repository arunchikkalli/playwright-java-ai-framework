package com.aiqa.reporting;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Merges Cucumber's native JSON step and hook details into the AIQA run report. */
public final class CucumberReportMerger {
    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    private CucumberReportMerger() { }

    public static void main(String[] args) {
        Path cucumberJson = Path.of("target", "cucumber.json");
        Path reportJson = Path.of("target", "aiqa-report", "report.json");
        Path rootReportJson = Path.of("target", "aiqa-report.json");
        Path dashboard = Path.of("target", "aiqa-report", "index.html");
        try {
            if (!Files.exists(cucumberJson)) {
                System.err.println("Cucumber JSON not found; leaving the AIQA report unchanged.");
                return;
            }
            Files.createDirectories(reportJson.getParent());
            RunReport report = Files.exists(reportJson)
                    ? MAPPER.readValue(reportJson.toFile(), RunReport.class)
                    : new RunReport();
            JsonNode features = MAPPER.readTree(cucumberJson.toFile());
            merge(features, report);
            report.generatedAt = Instant.now();
            report.recount();
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(reportJson.toFile(), report);
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(rootReportJson.toFile(), report);
            if (Files.exists(dashboard)) {
                String html = Files.readString(dashboard);
                String json = MAPPER.writeValueAsString(report)
                        .replace("<", "\\u003c").replace(">", "\\u003e").replace("&", "\\u0026");
                html = replaceEmbeddedReport(html, json);
                Files.writeString(dashboard, html);
            }
            System.out.println("Unified AIQA dashboard updated with Cucumber step details: "
                    + report.stepCount + " steps, " + report.hookCount + " hooks.");
        } catch (Exception e) {
            System.err.println("Could not merge Cucumber report into AIQA dashboard: " + e.getMessage());
            e.printStackTrace(System.err);
        }
    }

    private static void merge(JsonNode features, RunReport report) {
        if (features == null || !features.isArray()) return;
        for (JsonNode feature : features) {
            String uri = text(feature, "uri", "");
            String featureName = text(feature, "name", "");
            JsonNode elements = feature.path("elements");
            if (!elements.isArray()) continue;
            for (JsonNode element : elements) {
                if (!"scenario".equalsIgnoreCase(text(element, "type", "scenario"))) continue;
                String name = text(element, "name", "Unnamed scenario");
                String id = text(element, "id", "");
                ScenarioRecord record = findScenario(report, id, name, uri);
                if (record == null) {
                    record = new ScenarioRecord();
                    record.name = name;
                    record.feature = uri.isBlank() ? featureName : uri;
                    report.scenarios.add(record);
                }
                record.cucumberId = id;
                record.featureName = featureName;
                record.line = element.path("line").asInt(0);
                record.steps = new ArrayList<>();
                record.stepDurationMs = 0;
                appendHooks(element.path("before"), "Before", record);
                appendSteps(element.path("steps"), record);
                appendHooks(element.path("after"), "After", record);
                String derivedStatus = deriveStatus(record.steps);
                if (!derivedStatus.isBlank()) record.status = derivedStatus;
                // Overwrite wall-clock durationMs with the Cucumber-measured step+hook total.
                record.durationMs = record.stepDurationMs;
                if ("FAILED".equals(record.status)) {
                    String failure = record.steps.stream()
                            .filter(step -> "FAILED".equals(step.status) && step.error != null && !step.error.isBlank())
                            .map(step -> step.name + ": " + step.error)
                            .reduce((left, right) -> left + "\n\n" + right).orElse(null);
                    if (failure != null) record.error = failure;
                }
                JsonNode start = element.path("start_timestamp");
                if (start.isTextual()) {
                    try { record.startedAt = Instant.parse(start.asText()); } catch (Exception ignored) { }
                }
                JsonNode tags = element.path("tags");
                if (tags.isArray()) {
                    record.tags.clear();
                    for (JsonNode tag : tags) {
                        String tagName = text(tag, "name", "");
                        if (!tagName.isBlank() && !record.tags.contains(tagName)) record.tags.add(tagName);
                    }
                }
            }
        }
    }

    private static ScenarioRecord findScenario(RunReport report, String id, String name, String uri) {
        if (!id.isBlank()) {
            for (ScenarioRecord s : report.scenarios) if (id.equals(s.cucumberId)) return s;
        }
        for (ScenarioRecord s : report.scenarios) {
            if (name.equals(s.name) && (uri.isBlank() || uri.equals(s.feature))
                    && (s.cucumberId == null || s.cucumberId.isBlank())) return s;
        }
        return null;
    }

    private static void appendHooks(JsonNode hooks, String phase, ScenarioRecord record) {
        if (!hooks.isArray()) return;
        for (JsonNode hook : hooks) {
            JsonNode result = hook.path("result");
            StepRecord step = new StepRecord();
            step.type = "HOOK";
            step.keyword = phase;
            step.name = phase + " hook";
            step.status = normalizeStatus(text(result, "status", "unknown"));
            step.durationMs = nanosToMillis(result.path("duration"));
            step.error = nullableText(result, "error_message");
            step.location = text(hook.path("match"), "location", "");
            record.steps.add(step);
            record.stepDurationMs += step.durationMs;
        }
    }

    private static void appendSteps(JsonNode steps, ScenarioRecord record) {
        if (!steps.isArray()) return;
        for (JsonNode source : steps) {
            JsonNode result = source.path("result");
            StepRecord step = new StepRecord();
            step.type = "STEP";
            step.keyword = text(source, "keyword", "").trim();
            step.name = text(source, "name", "Unnamed step");
            step.status = normalizeStatus(text(result, "status", "unknown"));
            step.durationMs = nanosToMillis(result.path("duration"));
            step.error = nullableText(result, "error_message");
            step.location = text(source.path("match"), "location", "");
            step.line = source.path("line").asInt(0);
            record.steps.add(step);
            record.stepDurationMs += step.durationMs;
        }
    }

    private static String normalizeStatus(String status) {
        return switch (status == null ? "" : status.toUpperCase()) {
            case "PASSED" -> "PASSED";
            case "SKIPPED", "PENDING" -> "SKIPPED";
            case "FAILED", "UNDEFINED", "AMBIGUOUS" -> "FAILED";
            default -> "UNKNOWN";
        };
    }

    private static String deriveStatus(List<StepRecord> steps) {
        if (steps.stream().anyMatch(s -> "FAILED".equals(s.status))) return "FAILED";
        if (steps.stream().anyMatch(s -> "SKIPPED".equals(s.status))) return "SKIPPED";
        if (!steps.isEmpty() && steps.stream().allMatch(s -> "PASSED".equals(s.status))) return "PASSED";
        return "";
    }

    private static long nanosToMillis(JsonNode duration) {
        if (duration == null || duration.isMissingNode() || duration.isNull()) return 0;
        if (duration.isNumber()) return duration.asLong() / 1_000_000L;
        return 0;
    }

    private static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node == null ? null : node.path(field);
        return value == null || value.isMissingNode() || value.isNull() ? fallback : value.asText(fallback);
    }

    private static String nullableText(JsonNode node, String field) {
        String value = text(node, field, "");
        return value.isBlank() ? null : value;
    }

    private static String replaceEmbeddedReport(String html, String json) {
        String sentinel = "<!-- __AIQA_REPORT__ -->";
        int idx = html.indexOf(sentinel);
        if (idx < 0) return html; // sentinel absent — leave unchanged rather than corrupt the file
        // Replace everything from the sentinel to the end of the const r=…; line.
        int lineEnd = html.indexOf('\n', idx + sentinel.length());
        // The sentinel is on its own line; the const r= line follows on the next line.
        // Find the end of that next statement (the semicolon that closes const r=…;).
        int stmtEnd = html.indexOf(";\n", lineEnd + 1);
        if (stmtEnd < 0) stmtEnd = html.indexOf(';', lineEnd + 1);
        if (stmtEnd < 0) return html; // malformed template — leave unchanged
        return html.substring(0, idx)
                + sentinel + "\n<script>\nconst r=" + json + ";"
                + html.substring(stmtEnd + 1);
    }
}
