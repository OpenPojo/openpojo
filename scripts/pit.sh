#!/bin/bash
#
# Copyright (c) 2010-2026 Osman Shoukry
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
# or implied.
#
# See the License for the specific language governing permissions and
# limitations under the License.
#
# Runs PIT mutation testing and opens its report, target/pit-reports/index.html.
#
#   scripts/pit.sh                 every main class (about 10 minutes on 8 cores)
#   scripts/pit.sh changed         only the classes changed against origin/master, committed or not; then fails when
#                                  PIT scores the changed lines under 98%, as the check on a pull request does
#   scripts/pit.sh clean ...       runs mvn clean first
#   scripts/pit.sh ... -- ARGS     passes ARGS to Maven, e.g. -- -s ~/.m2/settings.xml
#
# PIT is given the main classes by name: it adds a field to each class it measures, and the tests' sample classes
# share their packages, so a package pattern would change the samples the tests check. PIT_BASE sets the branch
# `changed` compares with; PIT_THREADS the number of threads (default: all cores); PIT_LINK_BASE the commit's tree on
# GitHub, which the pull request's report links its lines to. The nightly mutation workflow and CI's Mutation testing
# job run this script too; with CI set, it opens nothing.

set -euo pipefail
cd "$(dirname "$0")/.."

clean=false
changed=false
while [ $# -gt 0 ]; do
  case "$1" in
    clean) clean=true ;;
    changed) changed=true ;;
    --) shift; break ;;
    *) echo "Usage: scripts/pit.sh [clean] [changed] [-- maven arguments]" >&2; exit 2 ;;
  esac
  shift
done

if [ "$clean" = true ]; then ./mvnw -B "$@" clean; fi

if [ "$changed" = true ]; then
  base=$(git merge-base "${PIT_BASE:-origin/master}" HEAD)
  mkdir -p target
  against() { git diff -U0 -M --no-color --no-ext-diff --src-prefix=a/ --dst-prefix=b/ "$@" || [ $? -eq 1 ]; }
  against "$base" -- src/main/java > target/pit-changed.diff
  git ls-files -z --others --exclude-standard -- 'src/main/java/*.java' | while IFS= read -r -d '' file; do
    against --no-index -- /dev/null "$file" >> target/pit-changed.diff
  done
  classes=$(python3 .github/scripts/mutation_gate.py classes --diff target/pit-changed.diff)
  if [ -z "$classes" ]; then
    echo "No code changed under src/main/java against ${PIT_BASE:-origin/master}: nothing to mutate."
    exit 0
  fi
fi

./mvnw -B "$@" -Djacoco.skip=true test-compile

if [ "$changed" = false ]; then
  classes=$(cd target/classes && find . -name '*.class' | sed 's|^\./||; s|\.class$||' | tr / . | sort | paste -sd, -)
fi

# An earlier run's pages would count as this one's.
rm -rf target/pit-reports
threads=${PIT_THREADS:-$(getconf _NPROCESSORS_ONLN)}
./mvnw -B "$@" -Djacoco.skip=true org.pitest:pitest-maven:mutationCoverage -Dthreads="$threads" \
  "-DtargetClasses=$classes"

report=target/pit-reports/index.html
echo "PIT's report: $PWD/$report"
if [ -z "${CI:-}" ]; then
  if command -v open > /dev/null; then open "$report"; elif command -v xdg-open > /dev/null; then xdg-open "$report"; fi
fi

if [ "$changed" = true ]; then
  python3 .github/scripts/mutation_gate.py check --diff target/pit-changed.diff --link-base "${PIT_LINK_BASE:-}" \
    --out target/mutation-gate
fi
