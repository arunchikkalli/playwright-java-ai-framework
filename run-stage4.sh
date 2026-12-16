
#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

if [[ $# -eq 0 ]]; then
  mvn -q -DskipTests compile exec:java \
    -Dexec.mainClass=com.aiqa.stage4.Stage4Pipeline
else
  exec_args=""

  for arg in "$@"; do
    printf -v quoted '"%s"' "$arg"

    if [[ -n "$exec_args" ]]; then
      exec_args+=" "
    fi

    exec_args+="$quoted"
  done

  mvn -q -DskipTests compile exec:java \
    -Dexec.mainClass=com.aiqa.stage4.Stage4Pipeline \
    "-Dexec.args=$exec_args"
fi
