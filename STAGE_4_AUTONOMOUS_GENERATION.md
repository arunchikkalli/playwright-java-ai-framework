# Stage 4 — Autonomous Test Generation and Validation

Stage 4 extends Stage 3 without replacing the existing checkout scenario, agents, Cucumber runner,
reporting service, or dashboard.

## Run requirement generation and static validation

```bash
./run-stage4.sh --requirement "Customer can sign in with email and password"
```

Or edit `requirements/requirement.txt` and run:

```bash
./run-stage4.sh
```

Artifacts are written to `target/stage4/`:
- `generated-tests/` — feature, step-definition and Page Object drafts from Stage 3.
- `stage4-report.json` — scenario/step/TODO counts and pipeline status.
- `STAGE4_REVIEW_GATE.md` — mandatory human review gates.

## Optional live DOM inspection

```bash
./run-stage4.sh --requirement "Customer can search products and add them to cart" \
  --inspect-url "https://your-test-app.example/" --headless true
```

The read-only Playwright inspector captures:
- `dom/dom-snapshot.txt` — visible body text.
- `dom/dom-elements.json` — interactive element attributes.
- `dom/locator-evidence.md` — accessible names, labels, placeholders and candidate locator evidence.

Install the browser once if required:

```bash
mvn exec:java -Dexec.mainClass=com.microsoft.playwright.CLI \
  -Dexec.args="install chromium"
```

## Safety / scope

This is a deterministic local Java pipeline, not an LLM-based autonomous agent. DOM inspection
records evidence; it does not guarantee selector correctness or infer business expectations.
Generated tests remain under `target/stage4/generated-tests` and are not automatically promoted
into `src/test`. Review acceptance-criteria traceability, selectors, test data, and assertions.
The pipeline does not execute generated tests or modify the app. Run reviewed tests separately
in an isolated test environment. Existing Cucumber checkout and dashboard flows are preserved.
