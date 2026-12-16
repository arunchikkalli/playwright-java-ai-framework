package com.aiqa.ai.agents;

/** Local deterministic QA specialist: TestPlannerAgent. */
public class TestPlannerAgent extends BaseAgent {
    public AgentResult plan(String requirement) {
        return ask("TestPlannerAgent", requirement);
    }
}
