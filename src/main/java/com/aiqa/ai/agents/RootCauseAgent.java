package com.aiqa.ai.agents;

/** Local deterministic QA specialist: RootCauseAgent. */
public class RootCauseAgent extends BaseAgent {
    public AgentResult diagnose(String failure) {
        return ask("RootCauseAgent", failure);
    }
}
