package com.aiqa.ai.agents;

/** Local deterministic QA specialist: TestExecutionAgent. */
public class TestExecutionAgent extends BaseAgent {
    public AgentResult assess(String executionContext) {
        return ask("TestExecutionAgent", executionContext);
    }
}
