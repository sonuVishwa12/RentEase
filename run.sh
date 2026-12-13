#!/usr/bin/env bash
set -euo pipefail

DEFAULT_JDK21="/usr/lib/jvm/java-21-openjdk-amd64"

java_major_version() {
  local java_bin="$1"
  local ver
  ver="$("$java_bin" -version 2>&1 | awk -F '"' '/version/ {print $2; exit}')"
  if [[ "$ver" == 1.* ]]; then
    echo "${ver#1.}" | cut -d. -f1
  else
    echo "$ver" | cut -d. -f1
  fi
}

use_jdk21=false
if [[ -z "${JAVA_HOME:-}" ]] || [[ ! -x "${JAVA_HOME}/bin/java" ]]; then
  use_jdk21=true
else
  major="$(java_major_version "${JAVA_HOME}/bin/java" || echo 0)"
  if [[ "${major:-0}" -lt 17 ]]; then
    use_jdk21=true
  fi
fi

if [[ "$use_jdk21" == true ]] && [[ -x "${DEFAULT_JDK21}/bin/java" ]]; then
  export JAVA_HOME="$DEFAULT_JDK21"
fi

export PATH="${JAVA_HOME}/bin:${PATH}"

exec ./mvnw spring-boot:run "$@"
