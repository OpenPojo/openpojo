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
"""Fails a change when PIT scores the lines it adds or changes under 98% in line coverage, mutation coverage or test
strength. scripts/pit.sh changed runs its three steps, on a branch and on a pull request:

  needed   before the build: prints why the change has to be built, or nothing when it has no code to score. Fails on a
           malformed .github/pit-exceptions.txt;
  classes  after it: prints the classes PIT has to mutate, comma-separated, or nothing when no changed line holds code.
           Fails on an exception that names nothing in the build;
  check    after PIT: scores the changed lines, prints what no test caught, and writes section.md to --out, the part of
           the code report comment on mutation testing. Exits with 1 under 98%.

PIT can only target whole classes, so its own thresholds would judge a touched class's old code too.

Standard library only: CI runs it with the runner's python3, before anything is installed.
"""

import argparse
import os
import re

import pit_scores
import pr_report

MINIMUM = 98
EXCEPTIONS = ".github/pit-exceptions.txt"
# PIT measures no line when none of its classes has a mutant, as for a change to an exception's constructors alone. This
# small class, mutated along with the changed ones, has two. Its own lines count only when they changed.
ALWAYS_MUTATED = "com.openpojo.validation.exception.ValidationException"

LITERAL_OR_COMMENT = re.compile(r'"""(?:\\.|[^\\])*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|//[^\n]*|/\*.*?\*/',
                                re.DOTALL)


def code_text(source):
    """The lines of a Java file without comments, and with an x for each line of a string or character."""
    def replacement(found):
        blank = "" if found.group().startswith("/") else "x"
        return "\n".join(blank for _ in found.group().split("\n"))
    return LITERAL_OR_COMMENT.sub(replacement, source).split("\n")


def opens_a_value(text, brace):
    """Whether this { opens an array's elements, part of the statement around them, and not a block or a body."""
    before = text[:brace].rstrip()
    return before.endswith(("]", "=", ",", "(")) or before.endswith("{") and opens_a_value(text, len(before) - 1)


def block_start(text, closing):
    """Where the block that ends with this } starts, when the statement goes on after it, as after a lambda's body."""
    if text[closing + 1:].lstrip()[:1] not in tuple(",).?:+-*/%&|^=<>!["):
        return None
    depth = 0
    for position in range(closing, -1, -1):
        depth += {"}": 1, "{": -1}.get(text[position], 0)
        if depth == 0:
            return position
    return None


def line_above(text, number, code):
    """The nearest line above this one, in the same statement, that has a number of its own; None when the statement
    starts here. javac numbers a later line of a statement only from its first call on, or not at all, so what stands
    there before the call, such as a comparison, has the number above."""
    joined = "\n".join(text)
    position = len("\n".join(text[:number]).rstrip(" \t\n;{}")) - 1
    line = joined.count("\n", 0, position + 1) + 1
    while position >= 0:
        char = joined[position]
        if char == "\n":
            line -= 1
        elif char == "}":
            start = block_start(joined, position)
            if start is None:
                return None
            line -= joined.count("\n", start, position)
            position = start
        elif char == ";" or char == "{" and not opens_a_value(joined, position):
            return None
        elif char == ")" and line < number and re.match(r"[ \t]*\n\s*(?!instanceof\b)[\w@]", joined[position + 1:]):
            return None  # The end of an if or a loop without braces: the next line is a statement of its own.
        elif not char.isspace() and line < number and line in code:
            return line
        position -= 1
    return None


def scored_lines(numbers, text, code):
    """The lines to score for these changed ones: each that holds code, and the one its statement's code before it has.
    """
    scored = set()
    for number in numbers:
        if number in code:
            scored.add(number)
        if re.fullmatch(r"[\s{}()\[\];,]*", text[number - 1]):
            continue
        above = line_above(text, number, code)
        if above:
            scored.add(above)
        # An operator at the end of a line has the number of what follows it.
        if number + 1 in code and re.search(r"[-+*/%&|^<>=]\s*$", text[number - 1]):
            scored.add(number + 1)
    return scored


def changed_code(diff_path, build):
    """{path: the lines to score} for the files where a changed line holds code."""
    changed = {}
    for path, numbers in pr_report.changed_lines(diff_path).items():
        code = pit_scores.code_lines(build.get(path, {}))
        scored = scored_lines(numbers, code_text(pit_scores.read_source(path)), code)
        if scored:
            changed[path] = scored
    return changed


def needed(diff_path, exceptions):
    """Why the change has to be built, or nothing."""
    for path, numbers in pr_report.changed_lines(diff_path).items():
        text = code_text(pit_scores.read_source(path))
        # A class moved to another package changes just these two in every class that uses it.
        if any(re.match(r"\s*(?!package\s|import\s)\S", text[number - 1]) for number in numbers):
            return "code changed in " + path
    touched = pr_report.touched_files(diff_path)
    if EXCEPTIONS in touched or exceptions and touched:
        return "the exceptions have to name classes and methods in the build"
    return ""


def on_changed_lines(mutants, lines, changed):
    return ([mutant for mutant in mutants if mutant.line in changed.get(mutant.path, ())],
            {path: {number: ran for number, ran in states.items() if number in changed[path]}
             for path, states in lines.items() if path in changed})


def section(result, mutants, lines, left_out, link_base=""):
    """The code report's part on mutation testing."""
    failed = [name for name, _ in pit_scores.LABELS if pit_scores.below(result[name], MINIMUM)]
    out = ["## Mutation testing", "", "| PIT on the changed lines, on JDK 21 | This PR | At least |", "|---|---|---|"]
    out += ["| %s | %s%s | %d%% |" % (label, pit_scores.ratio(result[name]), " ❌" if name in failed else "", MINIMUM)
            for name, label in pit_scores.LABELS]
    out.append("")
    if failed:
        out += ["**This PR fails the Mutation testing check.** A test has to run each changed line and fail for each "
                "mutant below; `scripts/pit.sh changed` checks it locally. Code no test can check goes in "
                "`.github/pit-exceptions.txt`, with the reason.", ""]
    alive = [mutant for mutant in mutants if not mutant.detected]
    if alive:
        out += ["<details open><summary>Mutants no test killed (%d)</summary>" % len(alive), "",
                "| Where | What PIT changed | Tests |", "|---|---|---|"]
        out += ["| %s | %s | %s |" % (pr_report.place(mutant.path, mutant.line, link_base),
                                      pit_scores.cell(mutant.description),
                                      "none runs it" if mutant.status == "NO_COVERAGE" else "all pass with it")
                for mutant in alive[:pr_report.MAX_ROWS]]
        if len(alive) > pr_report.MAX_ROWS:
            out.append("| %d more mutants, in the check's log | | |" % (len(alive) - pr_report.MAX_ROWS))
        out += ["", "</details>", ""]
    missed = missed_lines(lines)
    if missed:
        out += ["<details open><summary>Changed lines no test runs on JDK 21 (%d)</summary>" % len(missed), ""]
        out += ["- " + pr_report.place(path, number, link_base) for path, number in missed[:pr_report.MAX_ROWS]]
        if len(missed) > pr_report.MAX_ROWS:
            out.append("- %d more lines, in the check's log" % (len(missed) - pr_report.MAX_ROWS))
        out += ["", "</details>", ""]
    if left_out:
        out += ["%d mutants on changed lines are left out by `.github/pit-exceptions.txt`." % left_out
                if left_out > 1 else "1 mutant on a changed line is left out by `.github/pit-exceptions.txt`.", ""]
    return out


def missed_lines(lines):
    return sorted((path, number) for path, states in lines.items() for number, covered in states.items()
                  if not covered)


def log(result, mutants, lines, annotate):
    """What the run prints: the three numbers, then each surviving mutant and line no test runs."""
    failed = any(pit_scores.below(result[name], MINIMUM) for name, _ in pit_scores.LABELS)
    out = ["PIT on the changed lines, each at least %d%%:" % MINIMUM]
    out += ["  %-18s %s%s" % (label, pit_scores.ratio(result[name]),
                             "  TOO LOW" if pit_scores.below(result[name], MINIMUM) else "")
            for name, label in pit_scores.LABELS]
    found = [(mutant.path, mutant.line, "%s: %s" % ("No test runs this mutant" if mutant.status == "NO_COVERAGE"
                                                    else "No test killed this mutant", mutant.description))
             for mutant in mutants if not mutant.detected]
    found += [(path, number, "No test runs this line") for path, number in missed_lines(lines)]
    out += ["  %s:%d: %s" % entry for entry in sorted(found)]
    if annotate and failed:
        # On the diff too, where GitHub shows the first ten.
        out += [pit_scores.annotation(text, path, number) for path, number, text in sorted(found)]
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("step", choices=("needed", "classes", "check"))
    parser.add_argument("--diff", required=True, help="`git diff -U0` of the change")
    parser.add_argument("--exceptions", default=EXCEPTIONS, help="the classes and methods left out")
    parser.add_argument("--classes", default="target/classes", help="the compiled main classes")
    parser.add_argument("--report", default="target/pit-reports", help="the directory of PIT's XML and HTML reports")
    parser.add_argument("--link-base", default="", help="the measured commit's tree on GitHub")
    parser.add_argument("--out", default="target/mutation-gate", help="directory for section.md")
    args = parser.parse_args()

    exceptions = pit_scores.read_exceptions(args.exceptions)
    if args.step == "needed":
        print(needed(args.diff, exceptions))
        return 0
    build = pit_scores.read_build(args.classes)
    changed = changed_code(args.diff, build)
    if args.step == "classes":
        pit_scores.check_exceptions(exceptions, build)
        owners = {owner for path in changed for owner in build[path]}
        if owners and not any(ALWAYS_MUTATED in of_file for of_file in build.values()):
            raise SystemExit("%s is gone: name another small class with a mutant in mutation_gate.py." % ALWAYS_MUTATED)
        print(",".join(sorted(owners | {ALWAYS_MUTATED})) if owners else "")
        return 0

    measured = {path: build[path] for path in changed}
    everything, lines = pit_scores.read_report(args.report, measured, pit_scores.read_source)
    counted, lines = pit_scores.without_exceptions(everything, lines, exceptions, build)
    all_changed, _ = on_changed_lines(everything, {}, changed)
    mutants, lines = on_changed_lines(counted, lines, changed)
    result = pit_scores.scores(mutants, lines)
    os.makedirs(args.out, exist_ok=True)
    with open(os.path.join(args.out, "section.md"), "w", encoding="utf-8") as stream:
        stream.write("\n".join(section(result, mutants, lines, len(all_changed) - len(mutants), args.link_base)))
    print("\n".join(log(result, mutants, lines, os.environ.get("GITHUB_ACTIONS") == "true")))
    return 1 if any(pit_scores.below(score, MINIMUM) for score in result.values()) else 0


if __name__ == "__main__":
    raise SystemExit(main())
