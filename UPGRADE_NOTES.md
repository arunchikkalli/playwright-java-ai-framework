# Local Java agents upgrade

This version removes the OpenAI-compatible HTTP client and all API-key/provider configuration. The 11 specialist agents now use `LocalAgentEngine`, a deterministic Java rule engine. No Ollama, local model, external AI endpoint, token, or API credit is required.

Preserved: Java/Maven project structure, Playwright page/context setup, Cucumber runner and existing feature scenarios, failure screenshots, report JSON fields, standalone HTML dashboard, and dashboard server.

Validation performed in the packaging environment: Java 17 `javac --release 17` compilation of the complete agent/orchestrator source set succeeded, and a smoke harness invoked all 11 agents; all returned `COMPLETED`. Full `mvn clean test` was not run here because Maven is not installed in the packaging environment. Run it locally with the project's Java 17 Maven setup.

Important: these are rule-based QA agents, not generative AI/LLM agents. Their outputs are transparent heuristics and templates and should be reviewed by a tester.
