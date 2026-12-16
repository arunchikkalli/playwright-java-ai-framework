# AIQA — Playwright Java Automation Framework

A Java 17 + Maven + Playwright + Cucumber framework with local, deterministic QA agents and
execution reporting. No LLM, external AI provider, API key, or internet access is required.

## Technology

| Component | Version |
|---|---|
| Java | 17 |
| Maven | 3.9+ |
| Playwright Java | 1.65.1 |
| Cucumber JVM | 7.20.1 |
| JUnit Platform | 5.11.4 |
| Jackson | 2.18.2 |

---

## Quick start

```bash
mvn clean test
```

Open the dashboard after the run:

```bash
./open-dashboard.sh          # serves http://localhost:8080
# or open directly:
open target/aiqa-report/index.html
```

The placeholder dashboard (empty-state) is also written at `mvn compile` time, so
`./open-dashboard.sh` works before any test run has completed.

---

## Environment variables

Four step files share a common set of environment variables. Set them in your shell
or CI secret store before running the shop-related tests. See `.env.example` for the
full contract — copy it to `.env` (which is gitignored) and populate it locally.

### Authentication — required by shop login and checkout scenarios

| Variable | Used by | Description |
|---|---|---|
| `QA_SHOP_EMAIL` | `ShopLoginSteps`, `GeneratedShopCheckoutSteps`, `GeneratedAsARegisteredCustomerIWantToLogInToSteps` | Email address of the test account |
| `QA_SHOP_PASSWORD` | same | Password for the test account |
| `QA_SHOP_INVALID_PASSWORD` | `ShopLoginSteps` (negative test) | Optional. If unset, a hard-coded wrong value is used |

### Delivery details — required by the checkout scenario

| Variable | Description | Example |
|---|---|---|
| `QA_SHOP_FULL_NAME` | Full name on the delivery form | `Test User` |
| `QA_SHOP_STREET_ADDRESS` | Street address | `100 Test Street` |
| `QA_SHOP_CITY` | City | `Testville` |
| `QA_SHOP_POSTCODE` | Postcode / ZIP | `90000` |
| `QA_SHOP_COUNTRY` | Country (must match the select option label exactly) | `United Kingdom` |

**Export before running:**

```bash
export QA_SHOP_EMAIL='your-test-account@example.com'
export QA_SHOP_PASSWORD='YourTestPassword123!'
export QA_SHOP_FULL_NAME='Test User'
export QA_SHOP_STREET_ADDRESS='100 Test Street'
export QA_SHOP_CITY='Testville'
export QA_SHOP_POSTCODE='90000'
export QA_SHOP_COUNTRY='United Kingdom'
```

---

## Maven system properties

```bash
mvn test -Dbrowser=chromium       # chromium (default) | firefox | webkit
mvn test -Dheadless=true          # default: false
mvn test -DslowMo=0               # ms between actions, default: 500
mvn test -DbaseUrl=https://...    # override shop base URL
mvn test -Dgenerated.baseUrl=...  # base URL for generated draft scenarios
                                  # default: https://playwright-playground.com/shop
```

Install Playwright browsers if needed:

```bash
mvn exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

---

## Excluding draft scenarios

Generated draft scenarios are tagged `@draft`. To run the full suite without them:

```bash
mvn clean test -Pexclude-drafts
```

The `exclude-drafts` Maven profile sets `cucumber.filter.tags=not @draft`. Without the
profile, all scenarios including drafts are executed (the default behaviour is to run
everything).

---

## Reports and dashboard

After `mvn clean test`:

| Path | Contents |
|---|---|
| `target/aiqa-report/index.html` | Unified self-contained HTML dashboard |
| `target/aiqa-report/report.json` | Machine-readable run report |
| `target/aiqa-report.json` | Same report at root of target/ |
| `target/cucumber-report.html` | Native Cucumber HTML report |
| `target/cucumber.json` | Native Cucumber JSON (merged into dashboard) |
| `target/cucumber-junit.xml` | JUnit XML for CI integration |
| `target/screenshots/` | Full-page screenshots of failed scenarios |
| `target/aiqa-report-archive/` | Timestamped copies of prior run reports for trend analysis |

The dashboard includes scenario results, individual step and hook statuses, durations,
failure messages, agent recommendations, and screenshot links. The `ReportingIntelligenceAgent`
reads the archive directory and shows a pass-rate delta (▲/▼/→) versus the prior run.

---

## Local Java agents

All 11 specialist agents use deterministic Java heuristics — no generative AI, no API calls.
`COMPLETED` status means the rule engine ran, not that an LLM responded.

| Agent | Triggered by | Analysis |
|---|---|---|
| `TestPlannerAgent` | `@agents` feature / `plan()` | Risk areas and test-design checklist |
| `TestCaseGeneratorAgent` | `@agents` feature / `plan()` | Gherkin scenario templates |
| `TestDataAgent` | `@agents` feature / `plan()` | Synthetic data suggestions |
| `TestExecutionAgent` | `@Before` every non-`@agents` scenario | Browser, isolation, and wait checklist |
| `LocatorIntelligenceAgent` | `@After` on failure + `@agents` feature | Playwright locator recommendations |
| `SelfHealingAgent` | `@After` on failure | Failure-signature diagnosis |
| `FailureAnalysisAgent` | `@After` on failure | Evidence keyword classification |
| `RootCauseAgent` | `@After` on failure | Heuristic root-cause candidates |
| `CodeReviewAgent` | `@agents` feature | Lightweight static text-pattern checks |
| `RegressionAnalysisAgent` | `@agents` feature | Keyword-to-feature-area impact mapping |
| `ReportingIntelligenceAgent` | `@AfterAll` | Run summary + pass-rate trend vs prior run |

Demonstration scenarios (no browser required):

```bash
mvn clean test -Dcucumber.filter.tags="@agents"
```

---

## Running subsets

```bash
# Homepage smoke only
mvn clean test -Dcucumber.filter.tags="@smoke"

# Shop login scenarios only
mvn clean test -Dcucumber.filter.tags="@login"

# AI agent demonstrations only (no browser)
mvn clean test -Dcucumber.filter.tags="@agents"

# Everything except generated drafts
mvn clean test -Pexclude-drafts
```

---

## Stage 3 — generate test drafts from a requirement

```bash
./generate-tests.sh "Checkout supports guest users and saved addresses"
# or edit requirements/requirement.txt and run:
./generate-tests.sh
```

Output is written to `target/generated-tests/`. Review `REVIEW_BEFORE_EXECUTION.md` and
promote files manually to `src/test` after verifying locators, test data, and expected
outcomes against the application.

---

## Stage 4 — generation + DOM evidence + static validation

```bash
./run-stage4.sh --requirement "Customer can search and add products to cart"
# with live DOM inspection:
./run-stage4.sh --requirement "..." --inspect-url https://playwright-playground.com/shop --headless true
```

Output is written to `target/stage4/`. See `STAGE_4_AUTONOMOUS_GENERATION.md` for details.
Drafts are never auto-promoted or auto-executed.

---

## Architecture

```
Cucumber runner → Hooks → TestContext → Playwright browser
                       │
                       ├─ @Before  → TestExecutionAgent (every scenario)
                       ├─ @After   → FailureAnalysisAgent + RootCauseAgent
                       │             + SelfHealingAgent + LocatorIntelligenceAgent
                       │             (on failure only)
                       └─ @AfterAll → ReportingIntelligenceAgent (trend-aware)
                                   → ReportService.flush() [once, end of run]

AgentOrchestrator → 11 local Java agents → LocalAgentEngine (rule engine)

ReportService → target/aiqa-report/report.json
              → target/aiqa-report/index.html  (self-contained dashboard)
              → target/aiqa-report-archive/    (timestamped run history)

CucumberReportMerger → merges target/cucumber.json into the unified dashboard
                       (runs automatically after Surefire via exec-maven-plugin)
```
