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
"""PIT's three numbers, line coverage, mutation coverage and test strength, read from the report it leaves in
target/pit-reports, without the classes and methods .github/pit-exceptions.txt leaves out.

mutation_gate.py scores a pull request's changed lines with them, and mutation_report.py all of master.
"""

import collections
import glob
import html
import os
import re
import shutil
import subprocess
import xml.etree.ElementTree as ElementTree

SOURCE_ROOT = "src/main/java/"
LABELS = (("line", "Line coverage"), ("mutation", "Mutation coverage"), ("strength", "Test strength"))

Mutant = collections.namedtuple("Mutant", "path line status detected mutator description method test owner",
                                defaults=("",))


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
                              fields.get("killingTest", ""), fields["mutatedClass"]))
    return sorted(mutants)


# A source line in PIT's HTML report: whether a test ran it ("na" when it holds no code), its number and its text.
PAGE_LINE = re.compile(r"<td class='([^']*)'>\s*<a name='[^']*_(\d+)'/>.*?<pre><span[^>]*>(.*?)</span></pre>",
                       re.DOTALL)
PRIVATE_CLASS = re.compile(r"\s*private\s(?:static\s|final\s|abstract\s)*(?:class|enum)\s")


def read_page(page):
    """{line: whether a test ran it} for each line that holds code, from one file's page.

    Left out: the declaration of a private nested class when no test ran it. The code there is the constructor javac
    adds, which nothing calls in a class that only holds a constant, such as a singleton's Instance."""
    with open(page, encoding="utf-8") as stream:
        rows = PAGE_LINE.findall(stream.read())
    if not rows or [int(number) for _, number, _ in rows] != list(range(1, len(rows) + 1)) \
            or any(state not in ("covered", "uncovered", "na") for state, _, _ in rows):
        raise SystemExit("PIT's line coverage could not be read from %s: this version of PIT writes other HTML." % page)
    return {int(number): state == "covered" for state, number, text in rows
            if state != "na" and not (state == "uncovered" and PRIVATE_CLASS.match(html.unescape(text)))}


def read_lines(report):
    """{path: {line: whether a test ran it}} from the pages of PIT's HTML report: its linecoverage.xml names blocks, not
    lines. The report's front page counts them a little differently, by class, without the classes PIT did not mutate.
    """
    lines = {}
    for page in glob.glob(os.path.join(glob.escape(report), "*", "*.java.html")):
        package, name = os.path.split(page)
        lines[SOURCE_ROOT + os.path.basename(package).replace(".", "/") + "/" + name[:-len(".html")]] = read_page(page)
    return lines


PitException = collections.namedtuple("PitException", "owner method reason")


def read_exceptions(path):
    """The classes and methods left out, from lines such as `com.example.Foo: reason` or `com.example.Foo#bar: reason`.
    """
    exceptions = []
    with open(path, encoding="utf-8") as stream:
        for number, line in enumerate(stream, 1):
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            entry = re.fullmatch(r"([\w.$]+)(?:#([\w$]+|<init>|<clinit>))?:\s+(\S.*)", line)
            if not entry:
                raise SystemExit("%s:%d: expected `class: reason` or `class#method: reason`, not: %s"
                                 % (path, number, line))
            exceptions.append(PitException(entry.group(1), entry.group(2), entry.group(3)))
    return exceptions


def source_method(method):
    """The method a lambda's body was written in, as javac names it: bar for lambda$bar$0."""
    body = re.fullmatch(r"lambda\$(.+)\$\d+", method)
    if not body:
        return method
    return {"new": "<init>", "static": "<clinit>"}.get(body.group(1), body.group(1))


def exception_for(exceptions, owner, method):
    """The entry that leaves this method out, or None. A class's entry covers the classes nested in it; a method's
    covers its overloads and the lambdas in them, but no class nested in it, which has a name of its own."""
    for entry in exceptions:
        if entry.method is None:
            if owner == entry.owner or owner.startswith(entry.owner + "$"):
                return entry
        elif owner == entry.owner and source_method(method) == entry.method:
            return entry
    return None


def javap(class_file):
    home = os.environ.get("JAVA_HOME")
    tool = os.path.join(home, "bin", "javap") if home else shutil.which("javap")
    # Newer JDKs print the line numbers only with -c, along with the bytecode.
    return subprocess.run([tool or "javap", "-c", "-l", "-p", class_file], check=True, stdout=subprocess.PIPE,
                          encoding="utf-8").stdout


def class_methods(owner, listing):
    """{method: its lines} from `javap -c -l -p`; overloads share one entry."""
    methods, current = {}, None
    for line in listing.splitlines():
        numbered = re.fullmatch(r"\s+line (\d+): \d+", line)
        if numbered and current is not None:
            current.add(int(numbered.group(1)))
        elif line == "  static {};":
            current = methods.setdefault("<clinit>", set())
        elif re.match(r"  \S.*\(.*\).*;$", line):
            name = line.split("(", 1)[0].split()[-1]
            current = methods.setdefault("<init>" if name == owner else name, set())
    return methods


def read_report(report):
    """The mutants and lines of a PIT report. Each file with a mutant has to have a page."""
    mutants, lines = read_mutations(os.path.join(report, "mutations.xml")), read_lines(report)
    missing = {mutant.path for mutant in mutants} - set(lines)
    if missing:
        raise SystemExit("PIT's HTML report has no page for %s." % ", ".join(sorted(missing)))
    return mutants, lines


def without_exceptions(mutants, lines, exceptions, classes, read_class=javap):
    """The mutants and lines that count: those no exception leaves out. An entry has to name a class or method that is
    in the build, so one left behind by a rename or a removal fails here rather than sit in the file."""
    lines = {path: dict(states) for path, states in lines.items()}
    for top in sorted({entry.owner.split("$", 1)[0] for entry in exceptions}):
        base = os.path.join(classes, *top.split("."))
        methods = {}
        for class_file in glob.glob(glob.escape(base) + ".class") + glob.glob(glob.escape(base) + "$*.class"):
            owner = top + class_file[len(base):-len(".class")]
            for method, numbers in class_methods(owner, read_class(class_file)).items():
                methods[owner, method] = numbers
            methods.setdefault((owner, ""), set())
        for entry in exceptions:
            if entry.owner.split("$", 1)[0] == top and (entry.owner, entry.method or "") not in methods:
                raise SystemExit("The PIT exceptions name %s, which is not in the build: remove or correct the entry."
                                 % (entry.owner + ("#" + entry.method if entry.method else "")))
        left_out, kept = set(), set()
        for (owner, method), numbers in methods.items():
            (left_out if exception_for(exceptions, owner, method) else kept).update(numbers)
        states = lines.get(SOURCE_ROOT + top.replace(".", "/") + ".java", {})
        for number in left_out - kept:
            states.pop(number, None)
    return [mutant for mutant in mutants if not exception_for(exceptions, mutant.owner, mutant.method)], lines


def scores(mutants, lines):
    """{"line", "mutation", "strength"}: each as (what counts for it, out of how many). Mutation coverage counts every
    mutant; test strength only those a test reaches."""
    killed = sum(1 for mutant in mutants if mutant.detected)
    states = [covered for of_file in lines.values() for covered in of_file.values()]
    return {"line": (sum(states), len(states)), "mutation": (killed, len(mutants)),
            "strength": (killed, sum(1 for mutant in mutants if mutant.status != "NO_COVERAGE"))}


def below(score, minimum):
    """Whether a score is under a percentage; a score out of nothing never is."""
    good, total = score
    return total > 0 and 100.0 * good / total < minimum


def ratio(score):
    good, total = score
    return "–" if total == 0 else "%.2f%% (%s / %s)" % (100.0 * good / total, "{:,}".format(good),
                                                          "{:,}".format(total))


def cell(text):
    """Text as it is, in a Markdown table's cell: <init> is no HTML tag there, and a | no column."""
    return html.escape(text, quote=False).replace("|", "\\|")


def annotation(text, path="", line=0):
    """A GitHub Actions error, shown on the file's line when it names one."""
    def escape(value):
        return value.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
    where = " file=%s,line=%d" % (escape(path).replace(":", "%3A").replace(",", "%2C"), line) if path else ""
    return "::error%s::%s" % (where, escape(text))
