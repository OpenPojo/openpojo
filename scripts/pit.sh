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

gate() { PYTHONDONTWRITEBYTECODE=1 python3 .github/scripts/mutation_gate.py "$@" --diff target/pit-changed.diff; }

if [ "$clean" = true ]; then ./mvnw -B "$@" clean; fi

if [ "$changed" = true ]; then
  base=$(git merge-base "${PIT_BASE:-origin/master}" HEAD)
  mkdir -p target
  # Every line as text, whatever .gitattributes or the user's git settings say: a change the diff hides is not scored.
  against() {
    git diff -U0 --inter-hunk-context=0 -M --text --no-textconv --no-color --no-ext-diff --src-prefix=a/ \
      --dst-prefix=b/ "$@" || [ $? -eq 1 ]
  }
  against "$base" -- src/main/java .github/pit-exceptions.txt > target/pit-changed.diff
  git ls-files -z --others --exclude-standard -- 'src/main/java/*.java' | while IFS= read -r -d '' file; do
    against --no-index -- /dev/null "$file" >> target/pit-changed.diff
  done
  # Assigned first: a failure inside the test itself would read as nothing to mutate.
  why=$(gate needed)
  if [ -z "$why" ]; then
    echo "No code changed under src/main/java against ${PIT_BASE:-origin/master}: nothing to mutate."
    exit 0
  fi
fi

./mvnw -B "$@" -Djacoco.skip=true test-compile

if [ "$changed" = true ]; then
  classes=$(gate classes)
  if [ -z "$classes" ]; then
    echo "No line of code changed under src/main/java against ${PIT_BASE:-origin/master}: nothing to mutate."
    exit 0
  fi
else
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
  # A machine without a display opens nothing, and the scores still count.
  if command -v open > /dev/null; then
    open "$report" || true
  elif command -v xdg-open > /dev/null; then
    xdg-open "$report" || true
  fi
fi

if [ "$changed" = true ]; then
  gate check --link-base "${PIT_LINK_BASE:-}"
fi
