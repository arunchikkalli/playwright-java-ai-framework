package com.aiqa.ai.agents;

/** Local deterministic QA specialist: SelfHealingAgent. */
public class SelfHealingAgent extends BaseAgent {
    public AgentResult diagnose(String failure) {
        return ask("SelfHealingAgent", failure);
    }
}
