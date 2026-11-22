#!/usr/bin/env bash
# Local-only check for Fabric client game tests. The client gametest harness needs a real client
# (window + GL), so this is not run in headless CI.
set -euo pipefail

cd "$(dirname "$0")/.."

LOG=$(mktemp /tmp/fabric-client-gametest-XXXXXX.log)

env -u CI ./gradlew :fabric:runGameTestClient --console=plain > "$LOG" 2>&1 || {
	echo "fabric client game tests FAILED (gradle exit non-zero); log: $LOG"
	tail -20 "$LOG"
	exit 1
}

if grep -q "FABRIC-CLIENT-GAMETEST PASSED" "$LOG"; then
	grep "FABRIC-CLIENT-GAMETEST PASSED" "$LOG"
else
	echo "fabric client game tests FAILED (no PASSED marker); log: $LOG"
	tail -20 "$LOG"
	exit 1
fi
