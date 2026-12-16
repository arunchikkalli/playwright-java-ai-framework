# AIQA — Playwright Java Automation Framework

A Java 17 + Maven + Playwright Java + Cucumber framework with local, deterministic QA agents and execution reporting. The existing homepage feature, Cucumber runner/hooks, screenshots, JSON reports, and standalone HTML dashboard are retained.

## Technology
- Java 17 and Maven
- Playwright Java 1.65.1
- Cucumber JVM 7.20.1 + JUnit Platform 5.11.4
- Jackson JSON reporting
- Local Java rule engine (no LLM, external AI provider, API key, local model server, or network call)

## Run
```bash
mvn clean test
```

Runtime options:
```bash
mvn test -Dbrowser=chromium -Dheadless=true -DslowMo=0
mvn test -Dbrowser=firefox -Dheadless=false
mvn test -DbaseUrl=https://your-test-site.example/
```

Install Playwright browsers if needed:
```bash
mvn exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

## Reports and dashboard
After `mvn clean test`, open `target/aiqa-report/index.html`. The unified dashboard combines the local Java agent report with Cucumber JSON, including scenario results, individual step and hook statuses, durations, step failure messages, agent recommendations, and screenshot links. Structured output is written to `target/aiqa-report/report.json` and `target/aiqa-report.json`. The original Cucumber reports remain available at `target/cucumber-report.html`, `target/cucumber.json`, and `target/cucumber-junit.xml`. Failed scenario screenshots are stored under `target/screenshots/`. A Maven test-phase execution merges Cucumber details into the unified dashboard automatically after the Cucumber run completes.

Start the optional read-only dashboard server:
```bash
mvn -q -DskipTests compile exec:java -Dexec.mainClass=com.aiqa.reporting.DashboardServer -Dport=8080
```
Then open `http://localhost:8080`.

## Local Java agents (no OpenAI / Ollama / external API)
All 11 specialist agents execute deterministic, transparent Java heuristics. Their report status is `COMPLETED` when their local analysis runs; this means the rule engine completed, not that an LLM was called.

| Agent | Local analysis |
|---|---|
| `TestPlannerAgent` | Requirement signals, risk areas, and test-design checklist |
| `TestCaseGeneratorAgent` | Template-driven Gherkin scenario suggestions |
| `TestExecutionAgent` | Browser, isolation, waits, and evidence checklist |
| `LocatorIntelligenceAgent` | Keyword-guided Playwright locator recommendations |
| `SelfHealingAgent` | Failure-signature diagnosis and safe manual recovery suggestions |
| `FailureAnalysisAgent` | Evidence keyword classification and diagnostic steps |
| `RootCauseAgent` | Heuristic root-cause candidates with verification steps |
| `TestDataAgent` | Synthetic test-data suggestions and data-safety guidance |
| `CodeReviewAgent` | Lightweight static text-pattern checks |
| `RegressionAnalysisAgent` | Keyword-to-feature-area impact mapping |
| `ReportingIntelligenceAgent` | Run summary and reporting-quality checklist |

These are not generative AI/LLM agents. They do not require `AI_ENABLED`, `AI_API_KEY`, OpenAI, Ollama, internet access, or any external service. Their suggestions are advisory and never modify locators/assertions or change a failed test to passed. Rule-based checks have limitations: review suggestions and inspect the source diff/evidence before making QA decisions.

## Demonstration scenarios
```gherkin
When AI agents plan tests for "Checkout supports guest users and saved addresses"
When AI agents review the change "Checkout payment validation was updated"
```

## Architecture
```text
Cucumber runner -> Hooks -> TestContext -> Playwright browser
                         |
                         +-> failure screenshots / browser evidence
                         v
                 AgentOrchestrator -> 11 local Java agents -> LocalAgentEngine
                         |
                         v
                 ReportService -> JSON + standalone HTML dashboard
```

The report accumulator is per test JVM. Archive `target/aiqa-report` in CI for cross-run history; historical trend analytics are not inferred from a single run.

## Stage 3 — generate test drafts from a business requirement

Generate Cucumber and Playwright Java draft files using the local rule/template generator:

```bash
./generate-tests.sh "Checkout supports guest users and saved addresses"
```

Or paste the requirement into `requirements/requirement.txt` and run `./generate-tests.sh` with no arguments. Output is written under `target/generated-tests/`; see `STAGE_3_REQUIREMENT_GENERATOR.md` and the generated `REVIEW_BEFORE_EXECUTION.md` for the review and promotion process. Drafts are deliberately not added to the active test suite until their locators, test data, and expected outcomes have been checked against the application.

## Stage 3 — generate test drafts from a business requirement

Generate Cucumber and Playwright Java draft files using the local rule/template generator:

```bash
./generate-tests.sh "Checkout supports guest users and saved addresses"
```

Or paste the requirement into `requirements/requirement.txt` and run `./generate-tests.sh` with no arguments. Output is written under `target/generated-tests/`; see `STAGE_3_REQUIREMENT_GENERATOR.md` and the generated `REVIEW_BEFORE_EXECUTION.md` for the review and promotion process. Drafts are deliberately not added to the active test suite until their locators, test data, and expected outcomes have been checked against the application.
\n\n## Stage 4 — generation + DOM evidence + validation\n\nSee `STAGE_4_AUTONOMOUS_GENERATION.md`. Run `./run-stage4.sh --requirement \\\"your requirement\\\"` to generate drafts and a validation report. Add `--inspect-url https://your-test-app` to capture live DOM evidence with Playwright. Drafts are not auto-promoted or auto-executed.\n

## Shop login tests

A separate positive/negative login feature is available at
`src/test/resources/features/shop-login.feature`. It targets the same
`https://playwright-playground.com/shop` application as checkout and
reuses `QA_SHOP_EMAIL` / `QA_SHOP_PASSWORD`. The negative scenario uses
`QA_SHOP_INVALID_PASSWORD` when set, otherwise a deliberately invalid
test value.

Run only login scenarios:

```bash
mvn clean test -Dtest=RunCucumberTest -Dcucumber.filter.tags="@login"
```

The negative assertion checks for visible error feedback and verifies
that the authenticated `Sign out` control is absent. If the application
uses different invalid-login wording, adjust the recognized messages
in `ShopLoginSteps.verifyLoginError()` based on the actual DOM.
# playwright-java-ai-framework
