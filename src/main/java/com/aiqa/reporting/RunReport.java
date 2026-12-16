package com.aiqa.reporting;

import com.aiqa.ai.agents.AgentResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RunReport {
    public String runId = UUID.randomUUID().toString();
    public Instant generatedAt = Instant.now();
    public List<ScenarioRecord> scenarios = new ArrayList<>();
    public List<AgentResult> agentResults = new ArrayList<>();
    public int passed, failed, skipped;
    public int stepCount, passedSteps, failedSteps, skippedSteps, hookCount;
    public long durationMs;

    public void add(ScenarioRecord record) { scenarios.add(record); recount(); }

    public void recount() {
        passed = (int) scenarios.stream().filter(s -> "PASSED".equals(s.status)).count();
        failed = (int) scenarios.stream().filter(s -> "FAILED".equals(s.status)).count();
        skipped = (int) scenarios.stream().filter(s -> "SKIPPED".equals(s.status)).count();
        durationMs = scenarios.stream().mapToLong(s -> s.durationMs).sum();
        stepCount = passedSteps = failedSteps = skippedSteps = hookCount = 0;
        for (ScenarioRecord scenario : scenarios) {
            if (scenario.steps == null) continue;
            for (StepRecord step : scenario.steps) {
                if ("HOOK".equals(step.type)) { hookCount++; continue; }
                stepCount++;
                if ("PASSED".equals(step.status)) passedSteps++;
                else if ("FAILED".equals(step.status)) failedSteps++;
                else if ("SKIPPED".equals(step.status) || "PENDING".equals(step.status)) skippedSteps++;
            }
        }
    }
}
