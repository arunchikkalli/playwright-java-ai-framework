package com.aiqa.ai.agents;

/** Local deterministic QA specialist: ReportingIntelligenceAgent. */
public class ReportingIntelligenceAgent extends BaseAgent {
    public AgentResult summarize(String run) {
        return ask("ReportingIntelligenceAgent", run);
    }
}
