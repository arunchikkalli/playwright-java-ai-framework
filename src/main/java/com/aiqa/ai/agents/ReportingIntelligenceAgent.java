package com.aiqa.ai.agents;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Local deterministic QA specialist: ReportingIntelligenceAgent. */
public class ReportingIntelligenceAgent extends BaseAgent {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    /** Basic summary with no trend context. */
    public AgentResult summarize(String run) {
        return ask("ReportingIntelligenceAgent", run);
    }

    /**
     * Reads up to {@code maxHistory} prior archived reports from {@code archiveDir},
     * computes a pass-rate delta vs the most recent prior run, prepends a TREND line,
     * and delegates to the rule engine. Falls back to a plain summary if the archive
     * is empty or unreadable.
     */
    public AgentResult summarizeWithTrend(String run, Path archiveDir, int maxHistory) {
        List<RunSnapshot> history = readHistory(archiveDir, maxHistory);
        String trendLine = buildTrendLine(run, history);
        String enriched = trendLine.isBlank() ? run : "TREND: " + trendLine + "\n---\n" + run;
        return ask("ReportingIntelligenceAgent", enriched);
    }

    // ── history reader ────────────────────────────────────────────────────────

    private List<RunSnapshot> readHistory(Path archiveDir, int maxHistory) {
        List<RunSnapshot> snapshots = new ArrayList<>();
        if (archiveDir == null || !Files.isDirectory(archiveDir)) return snapshots;
        try {
            List<Path> files;
            try (var stream = Files.list(archiveDir)) {
                files = stream
                        .filter(p -> p.getFileName().toString().endsWith(".json"))
                        .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                        .toList();
            }
            // Take the most recent maxHistory entries.
            int start = Math.max(0, files.size() - maxHistory);
            for (Path file : files.subList(start, files.size())) {
                RunSnapshot snap = parse(file);
                if (snap != null) snapshots.add(snap);
            }
        } catch (IOException e) {
            // Unreadable archive — degrade gracefully to no-trend summary.
        }
        return snapshots;
    }

    private RunSnapshot parse(Path file) {
        try {
            JsonNode root = MAPPER.readTree(file.toFile());
            int passed  = root.path("passed").asInt(-1);
            int failed  = root.path("failed").asInt(-1);
            int skipped = root.path("skipped").asInt(-1);
            long durationMs = root.path("durationMs").asLong(0);
            String runId = root.path("runId").asText("");
            String generatedAt = root.path("generatedAt").asText("");
            if (passed < 0) return null;
            int total = passed + failed + skipped;
            return new RunSnapshot(runId, generatedAt, total, passed, failed, skipped, durationMs);
        } catch (Exception e) {
            return null;
        }
    }

    // ── trend computation ─────────────────────────────────────────────────────

    private String buildTrendLine(String currentEvidence, List<RunSnapshot> history) {
        if (history.isEmpty()) return "No prior archived runs found; this is the first recorded run.";

        RunSnapshot prior = history.get(history.size() - 1);
        int priorTotal = prior.total();
        int priorPassed = prior.passed();

        // Parse current run totals from the evidence string produced by Hooks.afterAll:
        // "Scenarios: N, passed: P, failed: F, skipped: S, durationMs: D"
        int curTotal   = extract(currentEvidence, "Scenarios:");
        int curPassed  = extract(currentEvidence, "passed:");
        int curFailed  = extract(currentEvidence, "failed:");
        int curSkipped = extract(currentEvidence, "skipped:");

        if (curTotal < 0 || priorTotal <= 0) {
            return "Prior run recorded (" + prior.generatedAt() + "): "
                    + priorPassed + "/" + priorTotal + " passed. Delta unavailable.";
        }

        double curRate   = (double) curPassed  / curTotal  * 100;
        double priorRate = (double) priorPassed / priorTotal * 100;
        double delta     = curRate - priorRate;

        String direction = delta > 0.5  ? "▲ improved"
                         : delta < -0.5 ? "▼ regressed"
                         :                "→ stable";
        String deltaStr = String.format("%+.1f%%", delta);

        StringBuilder sb = new StringBuilder();
        sb.append(direction).append(" ").append(deltaStr)
          .append(" vs prior run (").append(prior.generatedAt()).append(").")
          .append(" Current: ").append(curPassed).append("/").append(curTotal)
          .append(" passed (").append(String.format("%.1f%%", curRate)).append(")")
          .append(", ").append(curFailed).append(" failed")
          .append(", ").append(curSkipped).append(" skipped.")
          .append(" Prior: ").append(priorPassed).append("/").append(priorTotal)
          .append(" passed (").append(String.format("%.1f%%", priorRate)).append(").");

        if (history.size() > 1) {
            long consecutiveFailing = history.stream()
                    .filter(s -> s.failed() > 0)
                    .count();
            if (consecutiveFailing == history.size()) {
                sb.append(" NOTE: failures present in all ").append(history.size()).append(" archived runs.");
            }
        }
        return sb.toString();
    }

    private static int extract(String evidence, String key) {
        int idx = evidence.indexOf(key);
        if (idx < 0) return -1;
        int start = idx + key.length();
        // skip whitespace
        while (start < evidence.length() && evidence.charAt(start) == ' ') start++;
        int end = start;
        while (end < evidence.length() && (Character.isDigit(evidence.charAt(end)))) end++;
        if (end == start) return -1;
        try { return Integer.parseInt(evidence.substring(start, end)); }
        catch (NumberFormatException e) { return -1; }
    }

    private record RunSnapshot(
            String runId,
            String generatedAt,
            int total,
            int passed,
            int failed,
            int skipped,
            long durationMs) {}
}
