package com.aiqa.ai.agents;

/** Local deterministic QA specialist: TestDataAgent. */
public class TestDataAgent extends BaseAgent {
    public AgentResult propose(String need) {
        return ask("TestDataAgent", need);
    }
}
