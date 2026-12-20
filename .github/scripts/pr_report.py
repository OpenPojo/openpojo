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
"""Turns the build's JaCoCo, PMD, CPD and PIT reports into the code report CI shows on a pull request.

Writes these files to --out:
  report.md        the Markdown posted as the PR comment, cut to fit one if it must be;
  summary.md       the whole report, for the job summary;
  pmd.sarif        PMD's findings as SARIF 2.1.0, which master's CI uploads to GitHub code scanning (with --pmd);
  mutation.json    PIT's mutants in the mutation-testing-elements format, which master's CI uploads to the Stryker
                   Dashboard (with --mutations and no --diff: PIT mutated every class);
  mutants.json     each mutant's file, line and status, kept by master runs so a pull request, which mutates only
                   the classes it changes, can count the project's mutants with master's results for the others;
  metrics.json     the numbers, kept by master runs as the baseline the next pull requests compare against.

Standard library only: CI runs it with the runner's python3, before anything is installed.
"""

import argparse
import collections
import json
import os
import re
import xml.etree.ElementTree as ElementTree

MARKER = "<!-- openpojo-pr-report -->"
SOURCE_ROOT = "src/main/java/"
# A GitHub comment holds at most 65,536 characters; tables are cut well before that.
MAX_ROWS = 50
MAX_CHARS = 60000


def fit(body, footer_lines, limit=MAX_CHARS):
    """The report as one comment: whole if it fits, else cut at the last blank line outside any <details> block."""
    whole = "\n".join(body + footer_lines) + "\n"
    if len(whole) <= limit:
        return whole
    note = ["*The rest did not fit in a comment; the Code report job's summary has the whole report.*", ""]
    budget = limit - len("\n".join(note + footer_lines)) - 2
    size, depth, cut = 0, 0, 0
    for index, line in enumerate(body):
        size += len(line) + 1
        if size > budget:
            break
        depth += line.count("<details") - line.count("</details>")
        if line == "" and depth == 0:
            cut = index + 1
    return "\n".join(body[:cut] + note + footer_lines) + "\n"


def local_name(tag):
    return tag.rsplit("}", 1)[-1]


def counters(element):
    """The <counter> children of a JaCoCo element, as {type: [missed, covered]}."""
    found = {}
    for child in element:
        if local_name(child.tag) == "counter":
            found[child.get("type")] = [int(child.get("missed")), int(child.get("covered"))]
    return found


def read_jacoco(path):
    """Totals, per-file counters and per-file line data from jacoco.xml."""
    root = ElementTree.parse(path).getroot()
    files = {}
    lines = {}
    for package in root.iter("package"):
        for source in package.iter("sourcefile"):
            name = SOURCE_ROOT + package.get("name") + "/" + source.get("name")
            files[name] = counters(source)
            lines[name] = {int(line.get("nr")): tuple(int(line.get(key)) for key in ("mi", "ci", "mb", "cb"))
                           for line in source.iter("line")}
    return {"totals": counters(root), "files": files}, lines


def repo_path(path):
    """A report's absolute file name as a repository path, from src/main/java/ on."""
    path = path.replace("\\", "/")
    index = path.find(SOURCE_ROOT)
    return path[index:] if index >= 0 else path


Finding = collections.namedtuple("Finding", "path line priority rule message url ruleset end_line column end_column")


def read_pmd(path):
    """PMD's findings, as Finding tuples sorted by file and line."""
    findings = []
    for source in ElementTree.parse(path).getroot():
        if local_name(source.tag) == "file":
            name = repo_path(source.get("name"))
            for violation in source:
                if local_name(violation.tag) == "violation":
                    line = int(violation.get("beginline"))
                    findings.append(Finding(
                        name, line, int(violation.get("priority")), violation.get("rule"),
                        " ".join((violation.text or "").split()), violation.get("externalInfoUrl") or "",
                        violation.get("ruleset") or "", int(violation.get("endline") or line),
                        int(violation.get("begincolumn") or 0), int(violation.get("endcolumn") or 0)))
    return sorted(findings)


# How code scanning shows PMD's priorities: 1 and 2 as errors, 3 as warnings, 4 and 5 as notes.
SARIF_LEVELS = {1: "error", 2: "error", 3: "warning"}


def sarif(findings, pmd_version=""):
    """PMD's findings as a SARIF 2.1.0 log. Every run writes one, even with no findings: an upload with no results is
    how code scanning learns that the earlier alerts are fixed."""
    rules, index = [], {}
    for finding in findings:
        if finding.rule not in index:
            index[finding.rule] = len(rules)
            rule = {"id": finding.rule, "name": finding.rule, "shortDescription": {"text": finding.rule},
                    "defaultConfiguration": {"level": SARIF_LEVELS.get(finding.priority, "note")},
                    "properties": {"tags": [finding.ruleset] if finding.ruleset else []}}
            if finding.url:
                rule["helpUri"] = finding.url
            rules.append(rule)
    results = []
    for finding in findings:
        region = {"startLine": finding.line, "endLine": max(finding.end_line, finding.line)}
        if finding.column > 0:
            region["startColumn"] = finding.column
            if finding.end_column >= finding.column and finding.end_line == finding.line:
                region["endColumn"] = finding.end_column + 1
        results.append({
            "ruleId": finding.rule, "ruleIndex": index[finding.rule],
            "level": SARIF_LEVELS.get(finding.priority, "note"),
            "message": {"text": finding.message or finding.rule},
            "locations": [{"physicalLocation": {"artifactLocation": {"uri": finding.path, "uriBaseId": "%SRCROOT%"},
                                                "region": region}}],
            "properties": {"priority": finding.priority}})
    driver = {"name": "PMD", "informationUri": "https://pmd.github.io/", "rules": rules}
    if pmd_version:
        driver["version"] = pmd_version
    return {"$schema": "https://json.schemastore.org/sarif-2.1.0.json", "version": "2.1.0",
            "runs": [{"tool": {"driver": driver}, "results": results}]}


def read_cpd(path):
    """CPD's duplicated blocks, each as (lines in the block, its copies as (file, first line, last line))."""
    blocks = []
    for duplication in ElementTree.parse(path).getroot():
        if local_name(duplication.tag) == "duplication":
            copies = []
            for child in duplication:
                if local_name(child.tag) == "file":
                    first = int(child.get("line"))
                    copies.append((repo_path(child.get("path")), first, int(child.get("endline") or first)))
            blocks.append((int(duplication.get("lines")), copies))
    return blocks


Mutant = collections.namedtuple("Mutant", "path line status detected mutator description method test")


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


def mutant_rows(mutants):
    """The mutants as [path, line, status, detected] rows for mutants.json: all a count needs."""
    return [[mutant.path, mutant.line, mutant.status, mutant.detected] for mutant in mutants]


def read_mutants(path):
    """Mutant tuples from a mutants.json that main() wrote, without mutator, description, method or test."""
    with open(path, encoding="utf-8") as stream:
        return [Mutant(path, line, status, detected, "", "", "", "") for path, line, status, detected in
                json.load(stream)]


def project_mutants(own, master, redone, exists=os.path.exists):
    """A pull request's mutants for the whole project: its own, for the classes it changes, and master's last results
    for every other file it still has. redone holds the files PIT mutated again for the pull request."""
    redone = set(redone) | {mutant.path for mutant in own}
    return sorted(list(own) + [mutant for mutant in master if mutant.path not in redone and exists(mutant.path)])


def mutation_counts(mutants):
    """{"mutants", "covered", "killed"}: all mutants, those a test reached and those a test killed."""
    return {"mutants": len(mutants),
            "covered": sum(1 for mutant in mutants if mutant.status != "NO_COVERAGE"),
            "killed": sum(1 for mutant in mutants if mutant.detected)}


# How the mutation-testing-elements format names PIT's statuses.
ELEMENTS_STATUS = {"KILLED": "Killed", "SURVIVED": "Survived", "NO_COVERAGE": "NoCoverage", "TIMED_OUT": "Timeout",
                   "MEMORY_ERROR": "RuntimeError", "RUN_ERROR": "RuntimeError", "NON_VIABLE": "CompileError"}


def mutation_elements(mutants, read_source):
    """PIT's mutants as a mutation-testing-elements report (schema 1), the format the Stryker Dashboard shows.

    PIT reports a line, not a column, so each mutant spans its line's code. read_source(path) gives a file's text, or
    None when the file cannot be read; that file is left out.
    """
    files = {}
    for number, mutant in enumerate(mutants, 1):
        if mutant.path not in files:
            source = read_source(mutant.path)
            files[mutant.path] = None if source is None else {"language": "java", "source": source, "mutants": []}
        entry = files[mutant.path]
        if entry is None:
            continue
        lines = entry["source"].split("\n")
        text = lines[mutant.line - 1] if 0 < mutant.line <= len(lines) else ""
        start = len(text) - len(text.lstrip()) + 1
        end = max(len(text.rstrip()) + 1, start + 1)
        element = {"id": str(number), "mutatorName": mutant.mutator,
                   "description": mutant.description, "status": ELEMENTS_STATUS.get(mutant.status, "RuntimeError"),
                   "location": {"start": {"line": mutant.line, "column": start},
                                "end": {"line": mutant.line, "column": end}}}
        if mutant.detected and mutant.test:
            element["killedBy"] = [mutant.test]
        entry["mutants"].append(element)
    return {"$schema": "https://git.io/mutation-testing-schema", "schemaVersion": "1",
            "thresholds": {"high": 80, "low": 60},
            "files": {path: entry for path, entry in sorted(files.items()) if entry is not None}}


def changed_lines(diff_path):
    """The added or changed line numbers per file, from `git diff -U0 --src-prefix=a/ --dst-prefix=b/` output.

    A file's +++ line counts only in its header, between `diff --git` and the first hunk: an added line that starts
    with "++ " also begins with "+++ ". Git quotes a path with unusual characters; such paths are unquoted here.
    """
    changed = {}
    current = None
    in_header = False
    with open(diff_path, encoding="utf-8", errors="replace") as diff:
        for line in diff:
            if line.startswith("diff --git "):
                current, in_header = None, True
            elif in_header and line.startswith("+++ "):
                path = line[4:].rstrip("\n")
                if path.startswith('"') and path.endswith('"'):
                    path = path[1:-1].encode("latin-1", "backslashreplace").decode("unicode_escape") \
                        .encode("latin-1").decode("utf-8", "replace")
                current = path[2:] if path.startswith("b/") else None
                if current is not None:
                    changed.setdefault(current, set())
            elif line.startswith("@@") and current is not None:
                in_header = False
                hunk = re.match(r"@@ -\S+ \+(\d+)(?:,(\d+))? @@", line)
                if hunk:
                    start, count = int(hunk.group(1)), int(hunk.group(2) or "1")
                    changed[current].update(range(start, start + count))
    return {path: numbers for path, numbers in changed.items()
            if path.startswith(SOURCE_ROOT) and path.endswith(".java")}


def percent(counter):
    if not counter or sum(counter) == 0:
        return None
    return 100.0 * counter[1] / sum(counter)


def show_percent(value):
    return "–" if value is None else "%.2f%%" % value


def show_change(now, before):
    if now is None or before is None:
        return "–"
    change = now - before
    return "±0.00" if abs(change) < 0.005 else "%+.2f" % change


def show_ratio(counter):
    if not counter or sum(counter) == 0:
        return "–"
    return "%s (%s / %s)" % (show_percent(percent(counter)), "{:,}".format(counter[1]), "{:,}".format(sum(counter)))


def show_count(value):
    return "–" if value is None else "{:,}".format(value)


def show_count_change(now, before):
    if now is None or before is None:
        return "–"
    return "±0" if now == before else "{:+,}".format(now - before)


def ranges(numbers):
    """12, 15–17 for [12, 15, 16, 17]."""
    spans = []
    for number in sorted(numbers):
        if spans and number == spans[-1][1] + 1:
            spans[-1][1] = number
        else:
            spans.append([number, number])
    return ", ".join(str(a) if a == b else "%d–%d" % (a, b) for a, b in spans)


def short_path(path):
    return path[len(SOURCE_ROOT):] if path.startswith(SOURCE_ROOT) else path


def place(path, line, link_base):
    """`com/example/Foo.java:12`, linked to that line on GitHub when link_base names the commit's tree."""
    text = "`%s:%d`" % (short_path(path), line)
    return "[%s](%s/%s#L%d)" % (text, link_base, path, line) if link_base else text


def findings_table(findings, link_base):
    out = ["| Where | Rule | Priority | Finding |", "|---|---|---|---|"]
    for finding in findings[:MAX_ROWS]:
        rule = "[%s](%s)" % (finding.rule, finding.url) if finding.url else finding.rule
        out.append("| %s | %s | %d | %s |" % (place(finding.path, finding.line, link_base), rule, finding.priority,
                                              finding.message.replace("|", "\\|")))
    if len(findings) > MAX_ROWS:
        out.append("| %d more findings | | | |" % (len(findings) - MAX_ROWS))
    return out


MUTANT_STATUS = {"SURVIVED": "survived", "NO_COVERAGE": "no test reaches it"}


def mutants_table(mutants, link_base):
    out = ["| Where | Status | Method | Mutation |", "|---|---|---|---|"]
    for mutant in mutants[:MAX_ROWS]:
        out.append("| %s | %s | `%s` | %s |" % (place(mutant.path, mutant.line, link_base),
                                               MUTANT_STATUS.get(mutant.status, mutant.status), mutant.method,
                                               mutant.description.replace("|", "\\|")))
    if len(mutants) > MAX_ROWS:
        out.append("| %d more mutants | | | |" % (len(mutants) - MAX_ROWS))
    return out


def pr_section(metrics, baseline, lines, changed, findings, duplications, link_base="", mutants=None):
    """What the pull request's own changes look like: their coverage, findings, duplication and mutants."""
    out = ["# PR Quality Report", ""]
    if not changed:
        return out + ["This PR changes no Java code under `%s`, so there is nothing of its own to measure."
                      % SOURCE_ROOT, ""]

    line_counter, branch_counter, uncovered = [0, 0], [0, 0], {}
    for path, numbers in changed.items():
        data = lines.get(path, {})
        for number in numbers:
            missed, covered, missed_branches, covered_branches = data.get(number, (0, 0, 0, 0))
            if missed + covered > 0:
                line_counter[0 if covered == 0 else 1] += 1
                if covered == 0:
                    uncovered.setdefault(path, set()).add(number)
            branch_counter[0] += missed_branches
            branch_counter[1] += covered_branches
    on_changed = [finding for finding in (findings or ()) if finding.line in changed.get(finding.path, ())]
    touching = [copies for _, copies in (duplications or ())
                if any(path in changed and any(first <= number <= last for number in changed[path])
                       for path, first, last in copies)]

    if sum(line_counter) == 0:
        out += ["This PR adds or changes no executable line under `%s`." % SOURCE_ROOT, ""]
    out += ["| | This PR |", "|---|---|",
            "| Changed lines covered | %s |" % show_ratio(line_counter),
            "| Changed branches covered | %s |" % show_ratio(branch_counter)]
    if findings is not None:
        out.append("| PMD findings on changed lines | %s |" % show_count(len(on_changed)))
    if duplications is not None:
        out.append("| Duplicated blocks touching changed lines (CPD) | %s |" % show_count(len(touching)))
    survivors = []
    if mutants is not None:
        on_lines = [mutant for mutant in mutants if mutant.line in changed.get(mutant.path, ())]
        counts = mutation_counts(on_lines)
        survivors = sorted((mutant for mutant in on_lines if not mutant.detected),
                           key=lambda mutant: (mutant.status != "SURVIVED", mutant.path, mutant.line))
        out.append("| Mutants on changed lines killed (mutation coverage) | %s |"
                   % show_ratio([counts["mutants"] - counts["killed"], counts["killed"]]))
        out.append("| Mutants a test reaches killed (test strength) | %s |"
                   % show_ratio([counts["covered"] - counts["killed"], counts["killed"]]))
    out.append("")

    files = sorted(path for path in changed if path in metrics["coverage"]["files"])
    if files:
        before_files = baseline["coverage"]["files"] if baseline else {}
        out += ["<details%s><summary>Changed files (%d)</summary>" % (" open" if uncovered else "", len(files)), "",
                "| File | Lines | Change | Branches | Uncovered changed lines |", "|---|---|---|---|---|"]
        for path in files[:MAX_ROWS]:
            now = metrics["coverage"]["files"][path]
            then = before_files.get(path, {})
            out.append("| `%s` | %s | %s | %s | %s |" % (
                short_path(path), show_percent(percent(now.get("LINE"))),
                show_change(percent(now.get("LINE")), percent(then.get("LINE"))),
                show_percent(percent(now.get("BRANCH"))), ranges(uncovered.get(path, ())) or "–"))
        if len(files) > MAX_ROWS:
            out.append("| %d more files | | | | |" % (len(files) - MAX_ROWS))
        out += ["", "</details>", ""]

    if on_changed:
        out += ["<details open><summary>PMD findings on changed lines (%d)</summary>" % len(on_changed), ""]
        out += findings_table(on_changed, link_base)
        out += ["", "</details>", ""]

    if touching:
        out += ["<details open><summary>Duplicated blocks touching changed lines (%d)</summary>" % len(touching), ""]
        out += ["- " + ", ".join("`%s` %d–%d" % (short_path(path), first, last) for path, first, last in copies)
                for copies in touching[:MAX_ROWS]]
        out += ["", "</details>", ""]

    if survivors:
        out += ["<details open><summary>Mutants on changed lines no test killed (%d)</summary>" % len(survivors), "",
                "PIT changed the code like this and every test still passed. A test that checks the result would "
                "fail on the change.", ""]
        out += mutants_table(survivors, link_base)
        out += ["", "</details>", ""]
    return out


def mutation_percent(mutation, key):
    """Killed mutants as a percentage of all mutants ("mutants") or of those a test reaches ("covered")."""
    if not mutation or not mutation.get(key):
        return None
    return 100.0 * mutation["killed"] / mutation[key]


def project_section(metrics, baseline, findings=None, link_base="", mutation_note=""):
    """The whole project with this PR in it, against master's last report. mutation_note says where the mutation
    numbers come from."""
    before = baseline or {}
    totals, before_totals = metrics["coverage"]["totals"], before.get("coverage", {}).get("totals", {})
    out = ["# Project Quality Report", "", "| | This PR | master | Change |", "|---|---|---|---|"]
    for kind, label in (("LINE", "Line coverage"), ("BRANCH", "Branch coverage")):
        now, then = percent(totals.get(kind)), percent(before_totals.get(kind))
        out.append("| %s | %s | %s | %s |" % (label, show_ratio(totals.get(kind)), show_percent(then),
                                               show_change(now, then)))
    mutation, before_mutation = metrics.get("mutation"), before.get("mutation")
    if mutation or before_mutation:
        for key, label in (("mutants", "Mutation score (PIT)"), ("covered", "Test strength (PIT)")):
            now = mutation_percent(mutation, key)
            then = mutation_percent(before_mutation, key)
            shown = show_ratio([mutation[key] - mutation["killed"], mutation["killed"]]) if mutation else "–"
            out.append("| %s | %s | %s | %s |" % (label, shown, show_percent(then), show_change(now, then)))

    rows = []
    size, before_size = metrics["size"], before.get("size", {})
    for key, label in (("classes", "Classes"), ("methods", "Methods"), ("lines", "Executable lines"),
                       ("complexity", "Cyclomatic complexity")):
        rows.append((label, size.get(key), before_size.get(key)))
    if "cpd" in metrics:
        before_cpd = before.get("cpd", {})
        rows.append(("Duplicated blocks (CPD)", metrics["cpd"]["blocks"], before_cpd.get("blocks")))
        rows.append(("Duplicated lines (CPD)", metrics["cpd"]["lines"], before_cpd.get("lines")))
    if "pmd" in metrics:
        pmd, before_pmd = metrics["pmd"], before.get("pmd", {})
        rows.append(("PMD findings", pmd["total"], before_pmd.get("total")))
        then_priorities = before_pmd.get("priorities", {}) if before_pmd else {}
        for priority in sorted(set(pmd["priorities"]) | set(then_priorities)):
            rows.append(("&nbsp;&nbsp;priority %s" % priority, pmd["priorities"].get(priority, 0),
                         then_priorities.get(priority, 0) if before_pmd else None))
    out += ["| %s | %s | %s | %s |" % (label, show_count(now), show_count(then), show_count_change(now, then))
            for label, now, then in rows]
    out += ["", "Coverage changes are in percentage points. Classes, methods and lines are JaCoCo's counts of those "
                "that hold code; PMD runs its default rule set on `%s` (priority 1 is the most serious)."
            % SOURCE_ROOT, ""]
    if mutation or before_mutation:
        out += [("The mutation score is the share of PIT's mutants a test killed; test strength counts only the "
                 "mutants a test reaches. %s" % mutation_note).strip(), ""]
    if findings:
        out += ["<details><summary>All PMD findings (%d)</summary>" % len(findings), ""]
        out += findings_table(sorted(findings, key=lambda finding: (finding.priority, finding.path, finding.line)),
                              link_base)
        out += ["", "</details>", ""]
    return out


LEG = re.compile(r"(?:jacoco-)?jdk(\d+)-(.+)$")
LEG_MODES = {"standard": "", "deny": " (final fields denied)", "no-opens": " (no --add-opens)"}


def leg_name(artifact):
    """JDK 17 (no --add-opens) for the artifact jacoco-jdk17-no-opens."""
    leg = LEG.match(artifact)
    if not leg:
        return artifact
    return "JDK %s%s" % (leg.group(1), LEG_MODES.get(leg.group(2), " (%s)" % leg.group(2)))


def leg_order(artifact):
    """Sorts legs by JDK, each JDK's standard leg first."""
    leg = LEG.match(artifact)
    return (int(leg.group(1)), leg.group(2) != "standard", leg.group(2)) if leg else (0, True, artifact)


def footer(args, baseline):
    parts = []
    if args.sha and args.base_sha:
        parts.append("Measured on commit %s merged into %s at %s, as GitHub tests a pull request."
                     % (args.sha[:10], args.base_ref, args.base_sha[:10]))
    elif args.sha:
        parts.append("Commit %s." % args.sha[:10])
    if args.leg:
        parts.append("Coverage merges the tests of %d CI legs: %s."
                     % (len(args.leg), ", ".join(leg_name(leg) for leg in sorted(args.leg, key=leg_order))))
    if baseline and args.base_sha and baseline.get("sha") != args.base_sha:
        parts.append("Compared with master at %s, its latest green run: the base commit has no report yet."
                     % baseline.get("sha", "?")[:10])
    elif baseline:
        parts.append("Compared with master at %s." % baseline.get("sha", "?")[:10])
    else:
        parts.append("No master baseline yet: the next green CI run on master keeps one.")
    parts.append("The Code report job's summary shows the whole report.")
    return ["<sub>%s</sub>" % " ".join(parts)]


def read_text(path):
    """A file's text, or None when it cannot be read."""
    try:
        with open(path, encoding="utf-8") as stream:
            return stream.read()
    except OSError:
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--jacoco", required=True, help="target/site/jacoco/jacoco.xml")
    parser.add_argument("--pmd", help="target/pmd.xml; leave out to skip the PMD rows")
    parser.add_argument("--cpd", help="target/cpd.xml; leave out to skip the duplication rows")
    parser.add_argument("--diff", help="`git diff -U0` of the pull request; leave out on master")
    parser.add_argument("--mutations",
                        help="PIT's mutations.xml: every class without --diff, else the classes the pull request "
                             "changes; leave out to skip the mutation rows")
    parser.add_argument("--baseline-mutants", help="mutants.json from the latest green master run")
    parser.add_argument("--baseline", help="metrics.json from the latest green master run")
    parser.add_argument("--leg", action="append", default=[],
                        help="a CI leg whose coverage the JaCoCo report merges, e.g. jacoco-jdk17-no-opens; repeatable")
    parser.add_argument("--partial", action="store_true",
                        help="a CI leg failed, so the merged coverage leaves out its tests")
    parser.add_argument("--sha", default="", help="the commit the report is for")
    parser.add_argument("--link-base", default="",
                        help="the measured commit's tree on GitHub, e.g. https://github.com/o/r/blob/<sha>")
    parser.add_argument("--base-sha", default="", help="on a pull request, the commit it is merged into")
    parser.add_argument("--base-ref", default="master", help="on a pull request, the branch it is merged into")
    parser.add_argument("--out", required=True, help="directory for report.md and metrics.json")
    args = parser.parse_args()

    coverage, lines = read_jacoco(args.jacoco)
    totals = coverage["totals"]
    size = {key: sum(totals[kind]) for key, kind in (("classes", "CLASS"), ("methods", "METHOD"), ("lines", "LINE"),
                                                       ("complexity", "COMPLEXITY")) if kind in totals}
    metrics = {"sha": args.sha, "coverage": coverage, "size": size}
    findings = None
    if args.pmd:
        findings = read_pmd(args.pmd)
        priorities = {}
        for finding in findings:
            priorities[str(finding.priority)] = priorities.get(str(finding.priority), 0) + 1
        metrics["pmd"] = {"total": len(findings), "priorities": priorities}
    duplications = None
    if args.cpd:
        duplications = read_cpd(args.cpd)
        metrics["cpd"] = {"blocks": len(duplications),
                          "lines": sum(size * (len(copies) - 1) for size, copies in duplications)}
    baseline = None
    if args.baseline and os.path.exists(args.baseline):
        with open(args.baseline, encoding="utf-8") as stream:
            baseline = json.load(stream)
    changed = changed_lines(args.diff) if args.diff else None
    mutants = read_mutations(args.mutations) if args.mutations else None
    every_class = mutants is not None and changed is None
    mutation_note = ""
    if every_class:
        metrics["mutation"] = mutation_counts(mutants)
        mutation_note = "Every merge to master mutates every class."
    elif mutants is not None and args.baseline_mutants and os.path.exists(args.baseline_mutants):
        metrics["mutation"] = mutation_counts(project_mutants(mutants, read_mutants(args.baseline_mutants), changed))
        mutation_note = ("This pull request mutates only the classes it changes; for the others, its numbers take "
                         "master's last results, so a change only to tests shows in them after the merge.")
    elif mutants is not None:
        mutation_note = ("Master's last report kept no mutation results, so this pull request has numbers only for "
                         "the lines it changes, in the PR Quality Report.")
    else:
        mutation_note = "PIT did not run or failed on this commit, so it has no mutation numbers."

    report = [MARKER]
    if args.partial:
        report += ["> [!WARNING]", "> Not every CI leg passed, so the coverage below leaves out the failed legs' tests "
                   "and reads lower than it is. The footer names the legs that were merged.", ""]
    if changed is not None:
        report += pr_section(metrics, baseline, lines, changed, findings, duplications, args.link_base, mutants)
    report += project_section(metrics, baseline, findings, args.link_base, mutation_note)
    text = fit(report, footer(args, baseline))
    summary = "\n".join(report + footer(args, baseline)) + "\n"

    os.makedirs(args.out, exist_ok=True)
    with open(os.path.join(args.out, "report.md"), "w", encoding="utf-8") as stream:
        stream.write(text)
    with open(os.path.join(args.out, "summary.md"), "w", encoding="utf-8") as stream:
        stream.write(summary)
    with open(os.path.join(args.out, "metrics.json"), "w", encoding="utf-8") as stream:
        json.dump(metrics, stream, sort_keys=True)
    if every_class:
        with open(os.path.join(args.out, "mutation.json"), "w", encoding="utf-8") as stream:
            json.dump(mutation_elements(mutants, read_text), stream)
        with open(os.path.join(args.out, "mutants.json"), "w", encoding="utf-8") as stream:
            json.dump(mutant_rows(mutants), stream)
    if findings is not None:
        version = ElementTree.parse(args.pmd).getroot().get("version", "")
        with open(os.path.join(args.out, "pmd.sarif"), "w", encoding="utf-8") as stream:
            json.dump(sarif(findings, version), stream, indent=1)


if __name__ == "__main__":
    main()
