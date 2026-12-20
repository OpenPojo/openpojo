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
"""Turns PIT's mutations.xml into what the nightly mutation workflow publishes.

Writes these files to --out:
  mutation.json  the mutants in the mutation-testing-elements format, which the workflow uploads to the Stryker
                 Dashboard: the dashboard shows each mutant on its line and serves the README's badge;
  summary.md     the mutation score, test strength and the files with the most mutants no test killed, for the job
                 summary.

Standard library only: CI runs it with the runner's python3, before anything is installed.
"""

import argparse
import collections
import json
import os
import xml.etree.ElementTree as ElementTree

SOURCE_ROOT = "src/main/java/"
MAX_FILES = 15

Mutant = collections.namedtuple("Mutant", "path line status detected mutator description method test")


def local_name(tag):
    return tag.rsplit("}", 1)[-1]


def read_mutations(path):
    """PIT's mutants from mutations.xml, as Mutant tuples sorted by file and line. A mutant counts as killed when PIT
    marks it detected: a test failed, timed out or crashed with it in place."""
    mutants = []
    for mutation in ElementTree.parse(path).getroot():
        if local_name(mutation.tag) != "mutation":
            continue
        fields = {local_name(child.tag): (child.text or "").strip() for child in mutation}
        package = fields["mutatedClass"].split("$", 1)[0].rpartition(".")[0]
        name = SOURCE_ROOT + (package.replace(".", "/") + "/" if package else "") + fields["sourceFile"]
        mutants.append(Mutant(name, int(fields["lineNumber"]), mutation.get("status"),
                              mutation.get("detected") == "true", fields["mutator"].rsplit(".", 1)[-1],
                              fields.get("description", ""), fields.get("mutatedMethod", ""),
                              fields.get("killingTest", "")))
    return sorted(mutants)


def counts(mutants):
    """{"mutants", "covered", "killed"}: all mutants, those a test reaches and those a test killed."""
    return {"mutants": len(mutants),
            "covered": sum(1 for mutant in mutants if mutant.status != "NO_COVERAGE"),
            "killed": sum(1 for mutant in mutants if mutant.detected)}


# How the mutation-testing-elements format names PIT's statuses.
ELEMENTS_STATUS = {"KILLED": "Killed", "SURVIVED": "Survived", "NO_COVERAGE": "NoCoverage", "TIMED_OUT": "Timeout",
                   "MEMORY_ERROR": "RuntimeError", "RUN_ERROR": "RuntimeError", "NON_VIABLE": "CompileError"}


def mutation_elements(mutants, read_source):
    """The mutants as a mutation-testing-elements report (schema 1), the format the Stryker Dashboard shows.

    PIT reports a line, not a column, so each mutant spans its line's code. read_source(path) gives a file's text, or
    None when the file cannot be read; that file is left out.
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
        if mutant.detected and mutant.test:
            element["killedBy"] = [mutant.test]
        entry["mutants"].append(element)
    return {"$schema": "https://git.io/mutation-testing-schema", "schemaVersion": "1",
            "thresholds": {"high": 80, "low": 60},
            "files": {path: entry for path, entry in sorted(files.items()) if entry is not None}}


def ratio(killed, total):
    return "–" if total == 0 else "%.2f%% (%s / %s)" % (100.0 * killed / total, "{:,}".format(killed),
                                                          "{:,}".format(total))


def summary(mutants, sha=""):
    """The job summary: the two scores, each status's count and the files with the most mutants no test killed."""
    total = counts(mutants)
    out = ["# Mutation testing (PIT)", "", "| | |", "|---|---|",
           "| Mutation score | %s |" % ratio(total["killed"], total["mutants"]),
           "| Test strength | %s |" % ratio(total["killed"], total["covered"])]
    for status, number in sorted(collections.Counter(mutant.status for mutant in mutants).items()):
        out.append("| %s | %s |" % (status.replace("_", " ").lower(), "{:,}".format(number)))
    out += ["", "The mutation score is the share of mutants a test killed; test strength is the share killed of the "
                "mutants a test reaches. Timed-out mutants count as killed, as PIT counts them.", ""]
    alive = collections.Counter(mutant.path for mutant in mutants if not mutant.detected)
    if alive:
        out += ["| File | Mutants no test killed |", "|---|---|"]
        out += ["| `%s` | %d |" % (path[len(SOURCE_ROOT):] if path.startswith(SOURCE_ROOT) else path, number)
                for path, number in sorted(alive.items(), key=lambda item: (-item[1], item[0]))[:MAX_FILES]]
        out.append("")
    if sha:
        out += ["<sub>Commit %s.</sub>" % sha[:10]]
    return "\n".join(out) + "\n"


def read_text(path):
    """A file's text, or None when it cannot be read."""
    try:
        with open(path, encoding="utf-8") as stream:
            return stream.read()
    except OSError:
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--mutations", required=True, help="target/pit-reports/mutations.xml")
    parser.add_argument("--sha", default="", help="the commit PIT ran on")
    parser.add_argument("--out", required=True, help="directory for mutation.json and summary.md")
    args = parser.parse_args()

    mutants = read_mutations(args.mutations)
    os.makedirs(args.out, exist_ok=True)
    with open(os.path.join(args.out, "mutation.json"), "w", encoding="utf-8") as stream:
        json.dump(mutation_elements(mutants, read_text), stream)
    with open(os.path.join(args.out, "summary.md"), "w", encoding="utf-8") as stream:
        stream.write(summary(mutants, args.sha))


if __name__ == "__main__":
    main()
