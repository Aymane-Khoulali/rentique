#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

echo "========================================"
echo " RENTIQUE DATABASE REGRESSION SUITE"
echo "========================================"

source scripts/use-java17.sh

echo
echo "=== Compiling project and test classes ==="
mvn -q clean test-compile

echo
echo "=== Building runtime classpath ==="
mvn -q dependency:build-classpath \
    -Dmdep.outputFile=target/classpath.txt

CLASSPATH="target/classes:target/test-classes:$(cat target/classpath.txt)"
LOG_DIR="target/db-regression"
mkdir -p "$LOG_DIR"

TEST_DIR="src/test/java/ma/uir/awd/config"
TEST_COUNT=0
PASS_COUNT=0
FAIL_COUNT=0

echo
echo "=== Discovering executable database tests ==="

TEST_CLASSES=()

while IFS= read -r file; do
    if grep -Eq 'public[[:space:]]+static[[:space:]]+void[[:space:]]+main[[:space:]]*\(' "$file"; then
        class="$(basename "$file" .java)"
        TEST_CLASSES+=("$class")
    fi
done < <(find "$TEST_DIR" -maxdepth 1 -name '*.java' -type f | sort)

TEST_COUNT=${#TEST_CLASSES[@]}

echo "Discovered $TEST_COUNT executable test classes"

if [ "$TEST_COUNT" -ne 28 ]; then
    echo "FAIL: Expected 28 executable tests, found $TEST_COUNT"
    exit 1
fi

echo
echo "=== Running database integration tests ==="

for class in "${TEST_CLASSES[@]}"; do
    full_class="ma.uir.awd.config.$class"
    log_file="$LOG_DIR/$class.log"

    printf '\nRUN  %s\n' "$class"

    if java -cp "$CLASSPATH" "$full_class" \
        > "$log_file" 2>&1; then

        printf 'PASS %s\n' "$class"
        PASS_COUNT=$((PASS_COUNT + 1))

        grep -E \
          'passed, 0 failed|integration:|round-trip:|constraints:' \
          "$log_file" || true
    else
        printf 'FAIL %s\n' "$class"
        FAIL_COUNT=$((FAIL_COUNT + 1))

        echo "--- Failure log ---"
        tail -n 60 "$log_file"
        echo "-------------------"
    fi
done

echo
echo "========================================"
echo " RENTIQUE REGRESSION RESULTS"
echo "========================================"
echo "Discovered : $TEST_COUNT"
echo "Passed     : $PASS_COUNT"
echo "Failed     : $FAIL_COUNT"
echo "Logs       : $LOG_DIR"
echo "========================================"

if [ "$FAIL_COUNT" -ne 0 ]; then
    echo "REGRESSION FAILED"
    exit 1
fi

echo "REGRESSION PASSED"
