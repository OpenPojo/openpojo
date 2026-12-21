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
from test_pit_scores import FOO, PAGE, Files, page

HERE = os.path.dirname(os.path.abspath(__file__))
SOURCE = "package com.example;\n\nimport java.util.List;\n" + "    code();\n" * 40
LINK = "https://gh/blob/sha"


def diff(*hunks, path=FOO):
    """A `git diff -U0` that changes these (first line, how many) of the file."""
    return ("diff --git a/%s b/%s\n--- a/%s\n+++ b/%s\n" % ((path,) * 4)
            + "".join("@@ -1 +%d,%d @@\n" % hunk + "+x\n" * hunk[1] for hunk in hunks))


class ChangedCodeTest(Files):
    def classes(self, *diffs, source=SOURCE):
        return mutation_gate.class_patterns(mutation_gate.changed_code(
            self.write("pr.diff", "".join(diffs)), lambda path, number: source.split("\n")[number - 1]))

    def test_the_class_and_its_nested_classes(self):
        self.assertEqual("com.example.Foo,com.example.Foo$*", self.classes(diff((10, 1))))

    def test_several_classes_in_order(self):
        self.assertEqual("com.example.Bar,com.example.Bar$*,com.example.Foo,com.example.Foo$*",
                         self.classes(diff((10, 1)), diff((4, 2), path=FOO.replace("Foo", "Bar"))))

    def test_a_file_where_no_code_changed_is_left_out(self):
        self.assertEqual("", self.classes(diff((1, 3))))
        self.assertEqual("", self.classes(diff((10, 0))))
        self.assertEqual("", self.classes(diff((10, 1), path="src/test/java/com/example/FooTest.java")))
        self.assertEqual("", self.classes("diff --git a/README.md b/README.md\n--- a/README.md\n+++ b/README.md\n"
                                          "@@ -1 +1 @@\n+x\n"))

    def test_names_that_only_start_like_a_keyword_are_code(self):
        self.assertNotEqual("", self.classes(diff((1, 1)), source="importAll();"))


class SectionTest(Files):
    def section(self, changed, left_out=0):
        mutants, lines = mutation_gate.on_changed_lines(self.mutants(), pit_scores.read_lines(self.report()),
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
    def run_script(self, changes, command="check", exceptions="# none\n", html=PAGE, **env):
        self.write(FOO, SOURCE)
        args = ["--diff", self.write("pr.diff", changes)]
        if command == "check":
            args += ["--report", self.report(html), "--exceptions", self.write("exceptions.txt", exceptions),
                     "--link-base", LINK, "--out", os.path.join(self.dir, "out")]
        inherited = {key: value for key, value in os.environ.items() if key != "GITHUB_ACTIONS"}
        return subprocess.run([sys.executable, os.path.join(HERE, "mutation_gate.py"), command] + args, cwd=self.dir,
                              env=dict(inherited, **env), stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                              encoding="utf-8")

    def section(self):
        with open(os.path.join(self.dir, "out", "section.md"), encoding="utf-8") as stream:
            return stream.read()

    def test_prints_the_classes(self):
        self.assertEqual("com.example.Foo,com.example.Foo$*\n", self.run_script(diff((10, 1)), "classes").stdout)
        self.assertEqual("\n", self.run_script(diff((1, 1)), "classes").stdout)

    def test_passes_when_every_mutant_on_the_changed_lines_is_killed(self):
        done = self.run_script(diff((10, 1), (40, 1)), GITHUB_ACTIONS="true")
        self.assertEqual(0, done.returncode)
        self.assertNotIn("::error", done.stdout)
        self.assertIn("100.00% (2 / 2)", self.section())

    def test_fails_under_the_minimum_and_annotates_each_mutant_on_its_line(self):
        done = self.run_script(diff((10, 3)), GITHUB_ACTIONS="true")
        self.assertEqual(1, done.returncode)
        self.assertIn("::error file=%s,line=11::No test killed this mutant: replaced boolean | return with true" % FOO,
                      done.stdout)
        self.assertIn("::error file=%s,line=12::No test runs this mutant: removed call to run" % FOO, done.stdout)
        self.assertIn("::error file=%s,line=12::No test runs this line" % FOO, done.stdout)
        self.assertIn("fails the Mutation testing check", self.section())

    def test_a_line_no_test_runs_fails_without_any_mutant_on_it(self):
        done = self.run_script(diff((14, 1)), html=page({14: "uncovered"}))
        self.assertEqual(1, done.returncode)
        self.assertIn("Line coverage      0.00% (0 / 1)  TOO LOW", done.stdout)
        self.assertIn("Mutation coverage  –", done.stdout)
        self.assertIn("  %s:14: No test runs this line" % FOO, done.stdout)

    def test_an_exception_without_a_reason_fails(self):
        done = self.run_script(diff((10, 1)), exceptions="com.example.Foo\n")
        self.assertEqual(1, done.returncode)
        self.assertIn("exceptions.txt:1", done.stderr)


if __name__ == "__main__":
    unittest.main()
