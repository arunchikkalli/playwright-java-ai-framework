#!/usr/bin/env bash
set -euo pipefail
mvn clean test "$@"
echo
echo "Unified dashboard: target/aiqa-report/index.html"
echo "Merged JSON:       target/aiqa-report/report.json"
echo "Cucumber JSON:     target/cucumber.json"
echo "Screenshots:       target/screenshots/"
