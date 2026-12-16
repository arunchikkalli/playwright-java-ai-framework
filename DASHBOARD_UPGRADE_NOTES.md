# Unified dashboard upgrade

This upgrade combines the framework's existing AIQA run report with the native Cucumber JSON output.

## Dashboard additions

- Scenario totals and outcomes continue to come from the run report, reconciled with Cucumber results.
- Step-level results show keyword, step text, status, duration, source location, and failure message.
- Before/after lifecycle hooks are visible separately from test steps.
- Scenario rows show feature name, source line, tags, status, duration, step details, and screenshot links.
- The five demonstration agent results remain visible with their full local-rule analysis details.
- `DashboardServer` can serve screenshots from `target/screenshots/` as well as the dashboard and merged JSON.

## Automatic merge

The `exec-maven-plugin` execution `merge-cucumber-into-unified-dashboard` is bound to Maven's `test` phase after Surefire. It reads `target/cucumber.json`, merges the Cucumber details into `target/aiqa-report/report.json`, mirrors the merged data to `target/aiqa-report.json`, and refreshes the embedded data in `target/aiqa-report/index.html`.

The dashboard server repeats the merge as a fallback when launched, which is useful if a test run stopped before the Maven post-test merge goal.

## Run

```bash
mvn clean test
```

Open `target/aiqa-report/index.html`, or run:

```bash
./open-dashboard.sh
```

The original Cucumber HTML, JSON, and JUnit XML reports are retained.
