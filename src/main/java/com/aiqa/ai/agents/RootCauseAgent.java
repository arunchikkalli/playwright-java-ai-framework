package com.aiqa.ai.agents;

/** Local deterministic QA specialist: RootCauseAgent. */
public class RootCauseAgent extends BaseAgent {
    public AgentResult analyze(String failure) {
        return ask("RootCauseAgent", failure);
    }
}
