package com.aiqa.ai.agents;

/** Local deterministic QA specialist: FailureAnalysisAgent. */
public class FailureAnalysisAgent extends BaseAgent {
    public AgentResult analyze(String failure) {
        return ask("FailureAnalysisAgent", failure);
    }
}
