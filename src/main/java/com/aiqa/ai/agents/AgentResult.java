package com.aiqa.ai.agents;

import java.time.Instant;

public record AgentResult(String agent, String status, String summary, String details, Instant timestamp) {
    public static AgentResult skipped(String agent, String reason) { return new AgentResult(agent, "SKIPPED", reason, "", Instant.now()); }
    public static AgentResult completed(String agent, String summary, String details) { return new AgentResult(agent, "COMPLETED", summary, details, Instant.now()); }
    public static AgentResult failed(String agent, String summary, String details) { return new AgentResult(agent, "FAILED", summary, details, Instant.now()); }
}
