package com.aiqa.ai.agents;

/** Shared entry point for deterministic, local Java QA agents. */
public abstract class BaseAgent {
    protected AgentResult ask(String name, String input) {
        return LocalAgentEngine.analyze(name, input);
    }
}
