package com.aiqa.ai.agents;

/** Local deterministic QA specialist: CodeReviewAgent. */
public class CodeReviewAgent extends BaseAgent {
    public AgentResult review(String code) {
        return ask("CodeReviewAgent", code);
    }
}
