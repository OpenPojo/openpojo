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
"""Tests for mutation_gate.py. Run: python3 -m unittest discover -s .github/scripts"""

import os
import subprocess
import sys
import unittest

import mutation_gate
import pit_scores
from test_pit_scores import FOO, LISTINGS, MUTATIONS, PAGE, Files, page

HERE = os.path.dirname(os.path.abspath(__file__))
LINK = "https://gh/blob/sha"
SOURCE = """package com.example;

import java.util.List;

/* A comment; code(); */
public final class Foo {

  static {
  }
  int bar(int a, int b) {
    return a + b;
    call(a,
        // why
        "}" + b); // done
  }
}
""" + "  code();\n" * 30


def diff(*hunks, path=FOO):
    """A `git diff -U0` that changes these (first line, how many) of the file."""
    return ("diff --git a/%s b/%s\n--- a/%s\n+++ b/%s\n" % ((path,) * 4)
            + "".join("@@ -1 +%d,%d @@\n" % hunk + "+x\n" * hunk[1] for hunk in hunks))


class ScoredLinesTest(unittest.TestCase):
    TEXT = mutation_gate.code_text(SOURCE)

    def scored(self, *numbers):
        return mutation_gate.scored_lines(numbers, self.TEXT, {8, 11, 12, 15})

    def test_the_text_without_comments_and_literals(self):
        self.assertEqual(["", "public final class Foo {"], self.TEXT[4:6])
        self.assertEqual("        x + b); ", self.TEXT[13])
        self.assertEqual(["int c = x; ", " int d;"], mutation_gate.code_text("int c = '\"'; /* \" \n// */ int d;"))
        self.assertEqual(["s = x", "x;"], mutation_gate.code_text('s = """a; // "\nb""";'))

    def of(self, source, code, *numbers):
        """The lines scored in this source, which has code on these lines."""
        return mutation_gate.scored_lines(numbers, mutation_gate.code_text(source), code)

    def test_lines_that_hold_code_count_as_they_are(self):
        self.assertEqual({8, 11, 15}, self.scored(8, 11, 15))

    def test_a_line_without_a_number_counts_on_its_statement(self):
        self.assertEqual({12}, self.scored(14))

    def test_a_statement_counts_whole(self):
        source = "a();\nreturn x != null && y > 1\n    && z != y && isIt(z);\nb();"
        self.assertEqual({2, 3}, self.of(source, {1, 2, 3, 4}, 2))
        self.assertEqual({2, 3}, self.of(source, {1, 2, 3, 4}, 3))
        self.assertEqual({4}, self.of(source, {1, 2, 3, 4}, 4))

    def test_code_with_the_number_of_a_line_below(self):
        self.assertEqual({3}, self.of("a();\nString r = a != null\n    && n > 3\n    ? a : b;", {1, 3}, 2))

    def test_a_block_on_the_line_of_a_wrapped_condition(self):
        self.assertEqual({1, 2}, self.of("if (a == null\n    || n > 3) { return true; }\nb();", {1, 2, 3}, 2))
        self.assertEqual({1, 2}, self.of("for (int i = 0; i < n\n    && j > m; i++) {\n  b();\n}", {1, 2, 3}, 1))

    def test_the_elements_of_an_array_count_on_its_statement(self):
        for start in ("return new int[] {", "int[] x = {", "f(new int[] {", "int[][] x = { {"):
            self.assertEqual({2}, self.of("a();\n%s\n  a + b,\n  a - b };\nb();" % start, {1, 2, 5}, 4), start)

    def test_an_argument_after_a_lambda_or_a_class_counts_on_the_call_and_not_on_the_body(self):
        for start in ("return g(x -> {", "return g(new F() {"):
            source = "a();\n%s\n  int y = x;\n  return y;\n}, a + b);\nb();" % start
            self.assertEqual({2}, self.of(source, {1, 2, 3, 4, 6}, 5), start)
            self.assertEqual({4}, self.of(source, {1, 2, 3, 4, 6}, 4), start)

    def test_a_statement_after_a_block_or_a_header_without_braces_counts_alone(self):
        self.assertEqual({3}, self.of("if (a) {\n}\nb();", {1, 3}, 3))
        self.assertEqual({3}, self.of("if (a) {\n}\n++b;", {1, 3}, 3))
        self.assertEqual({2}, self.of("if (a)\n  b();", {1, 2}, 2))
        self.assertEqual({2}, self.of("for (int i = 0; i < n; i++)\n  b();", {1, 2}, 2))
        self.assertEqual({1}, self.of("if (a\n    && b)\n  c();", {1, 3}, 2))
        self.assertEqual({3}, self.of("A() {\n}\n<T> B(T t) {", {1, 3}, 3))

    def test_comments_brackets_and_declarations_count_on_no_line(self):
        self.assertEqual(set(), self.scored(1, 3, 4, 5, 6, 9, 10, 13, 16))


class NeededTest(Files):
    def needed(self, changes, exceptions=()):
        self.write(FOO, SOURCE)
        self.write("src/main/java/com/example/A b.java", SOURCE)
        path = self.write("pr.diff", changes)
        here = os.getcwd()
        os.chdir(self.dir)
        try:
            return mutation_gate.needed(path, exceptions)
        finally:
            os.chdir(here)

    def test_code(self):
        self.assertIn("code changed in " + FOO, self.needed(diff((11, 1))))
        self.assertIn("code changed", self.needed(diff((3, 9))))

    def test_only_comments_package_imports_or_blank_lines(self):
        for hunk in ((1, 5), (13, 1), (11, 0)):
            self.assertEqual("", self.needed(diff(hunk)), hunk)

    def test_files_outside_the_sources(self):
        self.assertEqual("", self.needed("diff --git a/README.md b/README.md\n--- a/README.md\n+++ b/README.md\n"
                                         "@@ -1 +1 @@\n+x\n"))

    def test_a_path_with_a_space_which_git_ends_with_a_tab(self):
        path = "src/main/java/com/example/A b.java"
        self.assertIn(path, self.needed(diff((11, 1), path=path).replace("+++ b/" + path, "+++ b/%s\t" % path)))

    def test_a_carriage_return_in_a_changed_line_hides_no_later_hunk(self):
        self.assertIn(FOO, self.needed(diff((13, 1)).replace("+x", "+// a\rdiff --git ") + "@@ -1 +11 @@\n+x\n"))

    def test_the_exceptions_are_checked_when_they_or_a_file_they_may_name_changed(self):
        entry = pit_scores.PitException("com.example.Foo", None, "why")
        deleted = "diff --git a/%s b/%s\ndeleted file mode 100644\n--- a/%s\n+++ /dev/null\n" % ((FOO,) * 3)
        self.assertEqual("", self.needed(deleted))
        self.assertIn("exceptions", self.needed(deleted, [entry]))
        self.assertIn("exceptions", self.needed(diff((1, 1), path=mutation_gate.EXCEPTIONS)))


class SectionTest(Files):
    def section(self, changed, left_out=0):
        mutants, lines = mutation_gate.on_changed_lines(self.mutants(), pit_scores.read_pages(self.report()),
                                                        {FOO: changed})
        return "\n".join(mutation_gate.section(pit_scores.scores(mutants, lines), mutants, lines, left_out, LINK))

    def test_a_change_under_the_minimum_names_each_mutant_and_line_with_a_link(self):
        text = self.section({10, 11, 12})
        self.assertIn("| Line coverage | 66.67% (2 / 3) ❌ | 98% |", text)
        self.assertIn("| Mutation coverage | 33.33% (1 / 3) ❌ | 98% |", text)
        self.assertIn("| Test strength | 50.00% (1 / 2) ❌ | 98% |", text)
        self.assertIn("**This PR fails the Mutation testing check.**", text)
        self.assertIn("Mutants no test killed (2)", text)
        self.assertIn("| [`com/example/Foo.java:11`](%s/%s#L11) | replaced boolean \\| return with true | "
                      "all pass with it |" % (LINK, FOO), text)
        self.assertIn("| [`com/example/Foo.java:12`](%s/%s#L12) | removed call to run | none runs it |"
                      % (LINK, FOO), text)
        self.assertIn("Changed lines no test runs on JDK 21 (1)", text)
        self.assertIn("- [`com/example/Foo.java:12`]", text)

    def test_only_changed_lines_count(self):
        text = self.section({10, 40, 50})
        self.assertIn("| Line coverage | 100.00% (2 / 2) | 98% |", text)
        self.assertIn("| Mutation coverage | 100.00% (2 / 2) | 98% |", text)
        self.assertNotIn("fails", text)
        self.assertNotIn("details", text)

    def test_changed_lines_with_nothing_to_score_pass(self):
        text = self.section({50})
        self.assertIn("| Test strength | – | 98% |", text)
        self.assertNotIn("fails", text)

    def test_mutants_left_out_are_counted(self):
        self.assertIn("1 mutant on a changed line is left out by", self.section({10}, 1))
        self.assertIn("2 mutants on changed lines are left out by", self.section({10}, 2))


class ScriptTest(Files):
    """Runs scripts/pit.sh changed in a small repository, with a Maven that leaves the given report and a javap that
    prints the given classes."""

    SAFE = mutation_gate.ALWAYS_MUTATED.rpartition(".")[2]

    def git(self, *args):
        subprocess.run(("git", "-c", "user.name=t", "-c", "user.email=t@example.invalid", "-c", "commit.gpgsign=false")
                       + args, cwd=self.dir, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)

    def setUp(self):
        super().setUp()
        root = os.path.dirname(os.path.dirname(HERE))
        for name in ("scripts/pit.sh", ".github/scripts/mutation_gate.py", ".github/scripts/pit_scores.py",
                     ".github/scripts/pr_report.py"):
            with open(os.path.join(root, name), encoding="utf-8") as stream:
                os.chmod(self.write(name, stream.read()), 0o755)
        self.write(mutation_gate.EXCEPTIONS, "# none\n")
        self.write(".gitignore", "target/\n*.log\n/mvnw\n/jdk/\n/report/\n")
        self.write(FOO, "// before\n" * 45)
        self.git("init", "-q")
        self.git("add", ".")
        self.git("commit", "-q", "-m", "base")

    def run_script(self, html=PAGE, mutations=MUTATIONS, listings=None, **env):
        self.report(html, mutations)
        os.chmod(self.write("mvnw", """#!/bin/sh
echo "$@" >> mvnw.log
case "$*" in *mutationCoverage*) cp -r report target/pit-reports ;; esac
"""), 0o755)
        jdk = self.java_home(listings)
        self.write("target/classes/%s.class" % mutation_gate.ALWAYS_MUTATED.replace(".", "/"),
                   'Compiled from "%s.java"\nclass %s {\n}\n' % (self.SAFE, mutation_gate.ALWAYS_MUTATED))
        inherited = {key: value for key, value in os.environ.items() if key != "GITHUB_ACTIONS"}
        return subprocess.run([os.path.join(self.dir, "scripts", "pit.sh"), "changed"], cwd=self.dir,
                              env=dict(inherited, CI="true", PIT_BASE="HEAD", PIT_LINK_BASE=LINK, JAVA_HOME=jdk, **env),
                              stdout=subprocess.PIPE, stderr=subprocess.PIPE, encoding="utf-8")

    def change(self, *numbers, name=FOO):
        """Changes these lines of the file to code, the rest stay as they are."""
        self.write(name, "".join("code();\n" if number in numbers else "// before\n" for number in range(1, 46)))

    def maven_runs(self):
        """How often Maven ran: once to compile, once more for PIT."""
        path = os.path.join(self.dir, "mvnw.log")
        if not os.path.exists(path):
            return []
        with open(path, encoding="utf-8") as stream:
            return stream.read().splitlines()

    def section(self):
        with open(os.path.join(self.dir, "target", "mutation-gate", "section.md"), encoding="utf-8") as stream:
            return stream.read()

    def test_passes_when_every_mutant_on_the_changed_lines_is_killed(self):
        self.change(10, 40)
        done = self.run_script(GITHUB_ACTIONS="true")
        self.assertEqual(0, done.returncode, done.stderr)
        self.assertNotIn("::error", done.stdout)
        self.assertIn("100.00% (2 / 2)", self.section())
        self.assertIn("-DtargetClasses=com.example.Foo,com.example.Foo$Inner," + mutation_gate.ALWAYS_MUTATED,
                      self.maven_runs()[1])

    def test_fails_under_the_minimum_and_annotates_each_mutant_on_its_line(self):
        self.change(10, 11, 12)
        done = self.run_script(GITHUB_ACTIONS="true")
        self.assertEqual(1, done.returncode)
        self.assertIn("  %s:11: No test killed this mutant: replaced boolean" % FOO, done.stdout)
        self.assertIn("::error file=%s,line=11::No test killed this mutant: replaced boolean | return with true" % FOO,
                      done.stdout)
        self.assertIn("::error file=%s,line=12::No test runs this mutant: removed call to run" % FOO, done.stdout)
        self.assertIn("::error file=%s,line=12::No test runs this line" % FOO, done.stdout)
        self.assertIn("fails the Mutation testing check", self.section())

    def test_a_line_no_test_runs_fails_without_any_mutant_on_it(self):
        self.change(13)
        done = self.run_script(html=page({13: "uncovered"}), mutations="<mutations/>")
        self.assertEqual(1, done.returncode)
        self.assertIn("Line coverage      0.00% (0 / 1)  TOO LOW", done.stdout)
        self.assertIn("Mutation coverage  –", done.stdout)
        self.assertIn("  %s:13: No test runs this line" % FOO, done.stdout)

    def test_a_new_class_without_a_mutant_fails_when_no_test_runs_it(self):
        name = FOO.replace("Foo", "Bad")
        self.change(4, name=name)
        listing = LISTINGS["Foo$Inner"].replace("Foo$Inner", "Bad").replace("Foo.java", "Bad.java").replace("11", "4")
        done = self.run_script(listings=dict(LISTINGS, Bad=listing))
        self.assertEqual(1, done.returncode)
        self.assertIn("  %s:4: No test runs this line" % name, done.stdout)

    def test_a_second_class_in_the_file_is_mutated_too(self):
        self.change(10)
        self.run_script(listings=dict(LISTINGS, Helper=LISTINGS["Foo$Inner"].replace("Foo$Inner", "Helper")))
        self.assertIn(",com.example.Helper,", self.maven_runs()[1])

    def test_a_change_to_comments_runs_nothing(self):
        self.write(FOO, "// after\n" * 45)
        done = self.run_script()
        self.assertEqual(0, done.returncode, done.stderr)
        self.assertIn("nothing to mutate", done.stdout)
        self.assertEqual([], self.maven_runs())

    def test_a_change_without_a_line_of_code_runs_no_pit(self):
        self.change(5)
        done = self.run_script()
        self.assertEqual(0, done.returncode, done.stderr)
        self.assertEqual(1, len(self.maven_runs()))

    def test_a_change_git_would_show_as_binary_still_counts(self):
        self.write(".gitattributes", "*.java -diff\n")
        self.change(12)
        self.assertEqual(1, self.run_script().returncode)

    def test_malformed_exceptions_fail_without_any_code_changed(self):
        self.write(mutation_gate.EXCEPTIONS, "com.example.Foo\n")
        done = self.run_script()
        self.assertEqual(1, done.returncode)
        self.assertIn("pit-exceptions.txt:1", done.stderr)

    def test_an_exception_that_names_nothing_in_the_build_fails_without_any_code_changed(self):
        self.write(mutation_gate.EXCEPTIONS, "com.example.Gone: why\n")
        done = self.run_script()
        self.assertEqual(1, done.returncode)
        self.assertIn("com.example.Gone", done.stderr)

    def test_an_exception_leaves_its_method_out(self):
        self.write(mutation_gate.EXCEPTIONS, "com.example.Foo#qux: why\n")
        self.change(10, 12)
        done = self.run_script()
        self.assertEqual(0, done.returncode, done.stdout + done.stderr)
        self.assertIn("1 mutant on a changed line is left out", self.section())


if __name__ == "__main__":
    unittest.main()
