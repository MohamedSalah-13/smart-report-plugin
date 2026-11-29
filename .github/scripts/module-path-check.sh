#!/usr/bin/env bash
# Runs the library on the module path: compiles a small program that has a module descriptor of its own
# (module-path-check/) against the built jars and their dependencies, and runs it with nothing on the class path.
# A program with a module-info - a JavaFX desktop program usually has one - loads the library this way, and no
# unit test does. Needs the modules built first: ./mvnw install -DskipTests.
set -euo pipefail
cd "$(dirname "$0")/../.."

case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) sep=';' ;; *) sep=':' ;; esac
java_bin=${JAVA_HOME:+$JAVA_HOME/bin/}
work=target/module-path-check
rm -rf "$work"
mkdir -p "$work/classes"

mvn_quiet() { ./mvnw -q -B -ntp -pl smart-report-fx "$@"; }
# What a program gets with smart-report-fx: its runtime dependencies, and JavaFX, which the program brings itself.
mvn_quiet dependency:build-classpath -Dmdep.outputFile="$work/runtime.txt" -DincludeScope=runtime
mvn_quiet dependency:build-classpath -Dmdep.outputFile="$work/provided.txt" -DincludeScope=provided -DexcludeScope=runtime
version=$(./mvnw -q -B -ntp help:evaluate -Dexpression=project.version -DforceStdout)
fx_jar="smart-report-fx/target/smart-report-fx-$version.jar"
[ -f "$fx_jar" ] || { echo "Build first: $fx_jar is missing." >&2; exit 1; }
# The paths come from files under smart-report-fx/target, where the plugin wrote them.
modules="$(cat "smart-report-fx/$work/runtime.txt")$sep$(cat "smart-report-fx/$work/provided.txt")$sep$fx_jar"

"${java_bin}javac" --module-path "$modules" -d "$work/classes" \
    .github/scripts/module-path-check/module-info.java .github/scripts/module-path-check/check/Main.java
"${java_bin}java" -Djava.awt.headless=true --module-path "$modules$sep$work/classes" \
    --module smart.report.check/check.Main
