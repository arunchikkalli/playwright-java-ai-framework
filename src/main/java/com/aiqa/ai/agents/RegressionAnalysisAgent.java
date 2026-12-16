package com.aiqa.ai.agents;

/** Local deterministic QA specialist: RegressionAnalysisAgent. */
public class RegressionAnalysisAgent extends BaseAgent {
    public AgentResult select(String change) {
        return ask("RegressionAnalysisAgent", change);
    }
}
