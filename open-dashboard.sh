#!/usr/bin/env bash
set -euo pipefail
mvn -q -DskipTests compile exec:java -Dexec.mainClass=com.aiqa.reporting.DashboardServer -Dport="${PORT:-8080}"
