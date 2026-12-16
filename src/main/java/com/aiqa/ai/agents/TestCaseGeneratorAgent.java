package com.aiqa.ai.agents;

/** Local deterministic QA specialist: TestCaseGeneratorAgent. */
public class TestCaseGeneratorAgent extends BaseAgent {
    public AgentResult generate(String requirement) {
        return ask("TestCaseGeneratorAgent", requirement);
    }
}
