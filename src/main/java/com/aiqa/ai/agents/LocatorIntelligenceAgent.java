package com.aiqa.ai.agents;

/** Local deterministic QA specialist: LocatorIntelligenceAgent. */
public class LocatorIntelligenceAgent extends BaseAgent {
    public AgentResult recommend(String pageEvidence) {
        return ask("LocatorIntelligenceAgent", pageEvidence);
    }
}
