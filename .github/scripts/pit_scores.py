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


def read_pages(report):
    """{path: {line: whether a test ran it}} from PIT's HTML report, which has a page for each file with a mutant."""
    lines = {}
    for page in glob.glob(os.path.join(glob.escape(report), "*", "*.java.html")):
        package, name = os.path.split(page)
        lines[SOURCE_ROOT + os.path.basename(package).replace(".", "/") + "/" + name[:-len(".html")]] = read_page(page)
    return lines


def javap(class_files):
    """These classes' methods with their descriptors, flags and line numbers, one class after the other."""
    home = os.environ.get("JAVA_HOME")
    tool = os.path.join(home, "bin", "javap") if home else shutil.which("javap") or "javap"
    return subprocess.run([tool, "-v", "-p"] + class_files, check=True, stdout=subprocess.PIPE, encoding="utf-8").stdout


def class_methods(owner, listing):
    """{(method, descriptor): its lines} from one class's part of javap's output, without the methods javac adds, such
    as bridges, which have the line of the class's declaration. A lambda's body is one too, but its lines are code."""
    methods, name, descriptor = {}, None, None
    of_enum = " extends java.lang.Enum<" in listing.split("{", 1)[0]
    for line in listing.splitlines():
        numbered = re.fullmatch(r"\s+line (\d+): \d+", line)
        if numbered and (name, descriptor) in methods:
            methods[name, descriptor].add(int(numbered.group(1)))
        elif line == "  static {};":
            name, descriptor = "<clinit>", None
        elif re.match(r"  [^\s#].*\(.*\).*;$", line):
            called = line.split("(", 1)[0].split()[-1]
            name, descriptor = "<init>" if called == owner else called, None
        elif name and descriptor is None and line.startswith("    descriptor: "):
            descriptor = line.split(": ", 1)[1]
            array = "()[L%s;" % owner.replace(".", "/")
            by_name = "(Ljava/lang/String;)L%s;" % owner.replace(".", "/")
            if not (of_enum and (name, descriptor) in (("values", array), ("valueOf", by_name))):
                methods[name, descriptor] = set()
        elif line.startswith("    flags: ") and "ACC_SYNTHETIC" in line and not (name or "").startswith("lambda$"):
            methods.pop((name, descriptor), None)
    return methods


def read_build(classes, read_classes=javap):
    """{path: {class: {(method, descriptor): its lines}}}: which classes and lines each source file compiled to."""
    files = sorted(os.path.join(folder, name) for folder, _, names in os.walk(classes) for name in names
                   if name.endswith(".class"))
    if not files:
        raise SystemExit("No compiled class in %s." % classes)
    parts = re.split(r'^ *Compiled from "([^"]+)"\n', read_classes(files), flags=re.MULTILINE)
    sources, listings = parts[1::2], parts[2::2]
    if len(sources) != len(files):
        raise SystemExit("javap listed %d of the %d classes in %s." % (len(sources), len(files), classes))
    build = {}
    for class_file, source, listing in zip(files, sources, listings):
        name = os.path.relpath(class_file, classes)[:-len(".class")].replace(os.sep, "/")
        path = SOURCE_ROOT + (os.path.dirname(name) + "/" if "/" in name else "") + source
        owner = name.replace("/", ".")
        build.setdefault(path, {})[owner] = class_methods(owner, listing)
    return build


def code_lines(methods_of_classes):
    """Every line of a file that holds code."""
    return {number for methods in methods_of_classes.values() for lines in methods.values() for number in lines}


def covered_methods(path):
    """The (class, method, descriptor) of each method a test ran, from PIT's linecoverage.xml. Read line by line: it
    names every test of every block, 200 MB for all of master."""
    covered = set()
    with open(path, encoding="utf-8") as stream:
        for line in stream:
            block = re.match(r"<block classname='([^']+)' method='([^'(]+)(\([^']*)'", line)
            if block:
                covered.add(tuple(html.unescape(part) for part in block.groups()))
    return covered


def lines_without_a_page(methods_of_classes, covered, text):
    """{line: whether a test ran it} for a file without a mutant, by the methods that ran. PIT mutates each if and each
    returned value, so such a method has no branch, except for a catch or a switch, whose lines count with it."""
    states = {}
    for owner, methods in methods_of_classes.items():
        for (method, descriptor), numbers in methods.items():
            for number in numbers:
                states[number] = states.get(number, False) or (owner, method, descriptor) in covered
    source = text.split("\n")
    return {number: ran for number, ran in states.items()
            if ran or not (number <= len(source) and PRIVATE_CLASS.match(source[number - 1]))}


def read_report(report, build, read_text):
    """The mutants PIT made, and {path: {line: whether a test ran it}} for every file it measured.

    PIT writes a page only for a file with a mutant, and nothing at all when no class has one. A file without a page, an
    exception's constructors for one, still has lines a test should run: linecoverage.xml says which methods it did."""
    if not os.path.exists(os.path.join(report, "mutations.xml")):
        raise SystemExit("PIT left no report in %s." % report)
    mutants, lines = read_mutations(os.path.join(report, "mutations.xml")), read_pages(report)
    missing = {mutant.path for mutant in mutants} - set(lines)
    if missing:
        raise SystemExit("PIT's HTML report has no page for %s." % ", ".join(sorted(missing)))
    covered = covered_methods(os.path.join(report, "linecoverage.xml"))
    for path, methods_of_classes in build.items():
        if path not in lines and code_lines(methods_of_classes):
            lines[path] = lines_without_a_page(methods_of_classes, covered, read_text(path))
    return mutants, lines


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


def check_exceptions(exceptions, build):
    """Fails on an entry that names no class or method in the build, such as one a rename or a removal left behind."""
    names = {(owner, method) for methods_of_classes in build.values() for owner, methods in methods_of_classes.items()
             for method in [None] + [name for name, _ in methods]}
    for entry in exceptions:
        if (entry.owner, entry.method) not in names:
            raise SystemExit("The PIT exceptions name %s, which is not in the build: remove or correct the entry."
                             % (entry.owner + ("#" + entry.method if entry.method else "")))


def without_exceptions(mutants, lines, exceptions, build):
    """The mutants and lines that count: those no exception leaves out. A line another method has too still counts."""
    check_exceptions(exceptions, build)
    counted = {}
    for path, states in lines.items():
        left_out, kept = set(), set()
        for owner, methods in build.get(path, {}).items():
            for (method, _), numbers in methods.items():
                (left_out if exception_for(exceptions, owner, method) else kept).update(numbers)
        counted[path] = {number: ran for number, ran in states.items() if number not in left_out - kept}
    return [mutant for mutant in mutants if not exception_for(exceptions, mutant.owner, mutant.method)], counted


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


def read_source(path):
    """A source file of the checkout, with \\n line ends. javac also ends a line at a lone carriage return and git does
    not, so with one their line numbers would differ."""
    with open(path, encoding="utf-8", newline="") as stream:
        text = stream.read().replace("\r\n", "\n")
    if "\r" in text:
        raise SystemExit("%s has a carriage return without a line feed: remove it." % path)
    return text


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
