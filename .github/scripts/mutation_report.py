#!/usr/bin/env python3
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
"""Turns PIT's report into what the nightly mutation workflow publishes, and fails when master scores under its floor.

Writes these files to --out:
  mutation.json  the mutants in the mutation-testing-elements format, which the workflow uploads to the Stryker
                 Dashboard: the dashboard shows each mutant on its line and serves the README's badge;
  summary.md     the line coverage, mutation coverage and test strength against their floors, and the files with the
                 most mutants no test killed, for the job summary.

Exits with 1 when one of the three is under the floor given for it, after writing both files.

Standard library only: CI runs it with the runner's python3, before anything is installed.
"""

import argparse
import collections
import json
import os

import pit_scores

MAX_FILES = 15


# How the mutation-testing-elements format names PIT's statuses.
ELEMENTS_STATUS = {"KILLED": "Killed", "SURVIVED": "Survived", "NO_COVERAGE": "NoCoverage", "TIMED_OUT": "Timeout",
                   "MEMORY_ERROR": "RuntimeError", "RUN_ERROR": "RuntimeError", "NON_VIABLE": "CompileError"}


def mutation_elements(mutants, read_source, exceptions=()):
    """The mutants as a mutation-testing-elements report (schema 1), the format the Stryker Dashboard shows.

    PIT reports a line, not a column, so each mutant spans its line's code. read_source(path) gives a file's text, or
    None when the file cannot be read; that file is left out. A mutant an exception leaves out is shown as ignored, with
    the reason, and does not count in the dashboard's score.
    """
    files, lines = {}, {}
    for number, mutant in enumerate(mutants, 1):
        if mutant.path not in files:
            source = read_source(mutant.path)
            files[mutant.path] = None if source is None else {"language": "java", "source": source, "mutants": []}
            lines[mutant.path] = None if source is None else source.split("\n")
        entry = files[mutant.path]
        if entry is None:
            continue
        source_lines = lines[mutant.path]
        text = source_lines[mutant.line - 1] if 0 < mutant.line <= len(source_lines) else ""
        start = len(text) - len(text.lstrip()) + 1
        end = max(len(text.rstrip()) + 1, start + 1)
        element = {"id": str(number), "mutatorName": mutant.mutator, "description": mutant.description,
                   "status": ELEMENTS_STATUS.get(mutant.status, "RuntimeError"),
                   "location": {"start": {"line": mutant.line, "column": start},
                                "end": {"line": mutant.line, "column": end}}}
        exception = pit_scores.exception_for(exceptions, mutant.owner, mutant.method)
        if exception:
            element.update(status="Ignored", statusReason=exception.reason)
        elif mutant.detected and mutant.test:
            element["killedBy"] = [mutant.test]
        entry["mutants"].append(element)
    return {"$schema": "https://git.io/mutation-testing-schema", "schemaVersion": "1",
            "thresholds": {"high": 80, "low": 60},
            "files": {path: entry for path, entry in sorted(files.items()) if entry is not None}}


def summary(mutants, scores, floors, left_out=0, sha=""):
    """The job summary: the three scores and their floors, each status's count and the files with the most mutants no
    test killed."""
    out = ["# Mutation testing (PIT)", "", "| | | Floor |", "|---|---|---|"]
    out += ["| %s | %s%s | %s |" % (label, pit_scores.ratio(scores[name]),
                                    " ❌" if pit_scores.below(scores[name], floors.get(name, 0)) else "",
                                    "%s%%" % floors[name] if name in floors else "–")
            for name, label in pit_scores.LABELS]
    out += ["", "| Mutants | |", "|---|---|"]
    out += ["| %s | %s |" % (status.replace("_", " ").lower(), "{:,}".format(number))
            for status, number in sorted(collections.Counter(mutant.status for mutant in mutants).items())]
    if left_out:
        out.append("| left out by `.github/pit-exceptions.txt` | %s |" % "{:,}".format(left_out))
    out += ["", "Mutation coverage is the share of mutants a test killed; test strength is the share killed of the "
                "mutants a test reaches. Timed-out mutants count as killed, as PIT counts them.", ""]
    raised = {name: raise_to(scores[name]) for name in floors if raise_to(scores[name]) > floors[name]}
    if raised and not any(pit_scores.below(scores[name], floors[name]) for name in floors):
        out += ["The floors in `.github/workflows/mutation.yml` can go up: %s."
                % ", ".join("%s to %s%%" % (label.lower(), raised[name]) for name, label in pit_scores.LABELS
                            if name in raised), ""]
    alive = collections.Counter(mutant.path for mutant in mutants if not mutant.detected)
    if alive:
        out += ["| File | Mutants no test killed |", "|---|---|"]
        out += ["| `%s` | %d |" % (path[len(pit_scores.SOURCE_ROOT):], number)
                for path, number in sorted(alive.items(), key=lambda item: (-item[1], item[0]))[:MAX_FILES]]
        out.append("")
    if sha:
        out += ["<sub>Commit %s.</sub>" % sha[:10]]
    return "\n".join(out) + "\n"


def raise_to(score):
    """The floor a score allows: rounded down to a tenth of a percent, then a tenth less. A few mutants end differently
    from run to run, by timing, and those must not fail a night on their own."""
    good, total = score
    return 0 if total == 0 else (1000 * good // total - 1) / 10


def read_text(path):
    """A file's text, or None when it cannot be read."""
    try:
        with open(path, encoding="utf-8") as stream:
            return stream.read()
    except OSError:
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--report", default="target/pit-reports", help="the directory of PIT's XML and HTML reports")
    parser.add_argument("--classes", default="target/classes", help="the compiled main classes")
    parser.add_argument("--exceptions", default=".github/pit-exceptions.txt", help="the classes and methods left out")
    for name, label in pit_scores.LABELS:
        parser.add_argument("--%s-floor" % name, type=float, help="the percentage under which %s fails the run"
                            % label.lower())
    parser.add_argument("--sha", default="", help="the commit PIT ran on")
    parser.add_argument("--out", required=True, help="directory for mutation.json and summary.md")
    args = parser.parse_args()

    build = pit_scores.read_build(args.classes)
    everything, lines = pit_scores.read_report(args.report, build, pit_scores.read_source)
    exceptions = pit_scores.read_exceptions(args.exceptions)
    mutants, lines = pit_scores.without_exceptions(everything, lines, exceptions, build)
    scores = pit_scores.scores(mutants, lines)
    floors = {name: getattr(args, name + "_floor") for name, _ in pit_scores.LABELS
              if getattr(args, name + "_floor") is not None}
    os.makedirs(args.out, exist_ok=True)
    with open(os.path.join(args.out, "mutation.json"), "w", encoding="utf-8") as stream:
        json.dump(mutation_elements(everything, read_text, exceptions), stream)
    with open(os.path.join(args.out, "summary.md"), "w", encoding="utf-8") as stream:
        stream.write(summary(mutants, scores, floors, len(everything) - len(mutants), args.sha))

    failed = [(name, label) for name, label in pit_scores.LABELS if pit_scores.below(scores[name], floors.get(name, 0))]
    for name, label in failed:
        print(pit_scores.annotation("%s is %s, under its floor of %s%%"
                                    % (label, pit_scores.ratio(scores[name]), floors[name])))
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
