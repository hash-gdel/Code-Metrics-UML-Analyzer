#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
mode="${1:-jar}"

work="$(mktemp -d "$root/.packaging-smoke.XXXXXX")"
trap 'rm -rf "$work"' EXIT

mkdir -p "$work/input/clean"
mkdir -p "$work/input/quality"
mkdir -p "$work/input/broken"
mkdir -p "$work/input/architecture/ui"
mkdir -p "$work/input/architecture/database"
mkdir -p "$work/output"

cat > "$work/input/clean/Example.java" <<'JAVA'
class Example {
    void work() {}
}
JAVA

cat > "$work/input/quality/Example.java" <<'JAVA'
class Example {
    void work(int a, int b) {}
}
JAVA

cat > "$work/input/broken/Example.java" <<'JAVA'
class Example {
    MissingType dependency;
}
JAVA

cat > "$work/input/architecture/ui/Dashboard.java" <<'JAVA'
package ui;

import database.Repository;

public class Dashboard {
    private Repository repository;
}
JAVA

cat > "$work/input/architecture/database/Repository.java" <<'JAVA'
package database;

public class Repository {}
JAVA

echo "forbid ui -> database" > "$work/input/rules.txt"

case "$mode" in
    jar)
        jar="$root/cli/target/cli-1.0-SNAPSHOT-standalone.jar"
        test -f "$jar"
        command=(java -jar "$jar")
        input="$work/input"
        output="$work/output"
        ;;
    docker)
        command=(docker run --rm
            --mount "type=bind,source=$work/input,target=/input,readonly"
            --mount "type=bind,source=$work/output,target=/output"
            codemetrics:local)
        input="/input"
        output="/output"
        ;;
    *)
        echo "Usage: $0 jar|docker"
        exit 1
        ;;
esac

assert_exit() {
    local expected="$1"
    local name="$2"
    shift 2

    local actual=0
    "${command[@]}" "$@" > "$work/result.log" 2>&1 || actual=$?

    if [ "$actual" -ne "$expected" ]; then
        echo "FAIL: $name — expected $expected, got $actual"
        cat "$work/result.log"
        exit 1
    fi

    echo "PASS: $name (exit $actual)"
}

assert_exit 0 "Clean analysis and HTML report" \
    "$input/clean" \
    --html "$output/report.html" \
    --allow-skipped

test -s "$work/output/report.html"
grep -q "Example" "$work/output/report.html"

assert_exit 1 "Architecture violation" \
    "$input/architecture" \
    --rules "$input/rules.txt" \
    --allow-skipped

assert_exit 2 "Mandatory quality violation" \
    "$input/quality" \
    --threshold LONG_PARAMETER_LIST=1 \
    --severity LONG_PARAMETER_LIST=ERROR \
    --allow-skipped

assert_exit 3 "Invalid arguments"

assert_exit 4 "Incomplete source analysis" \
    "$input/broken" \
    --allow-skipped

echo "All $mode packaging smoke tests passed."
