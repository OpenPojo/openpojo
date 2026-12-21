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
"""Tests for pr_report.py. Run: python3 -m unittest discover -s .github/scripts"""

import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest

import pr_report

HERE = os.path.dirname(os.path.abspath(__file__))

JACOCO = """<?xml version="1.0" encoding="UTF-8"?>
<report name="openpojo">
  <package name="com/example">
    <sourcefile name="Foo.java">
      <line nr="10" mi="0" ci="3" mb="0" cb="0"/>
      <line nr="11" mi="2" ci="0" mb="1" cb="1"/>
      <line nr="12" mi="1" ci="1" mb="0" cb="0"/>
      <counter type="LINE" missed="1" covered="2"/>
      <counter type="BRANCH" missed="1" covered="1"/>
    </sourcefile>
    <counter type="LINE" missed="1" covered="2"/>
  </package>
  <counter type="INSTRUCTION" missed="3" covered="4"/>
  <counter type="BRANCH" missed="1" covered="1"/>
  <counter type="LINE" missed="1" covered="2"/>
  <counter type="COMPLEXITY" missed="1" covered="2"/>
  <counter type="METHOD" missed="0" covered="2"/>
  <counter type="CLASS" missed="0" covered="1"/>
</report>
"""

PMD = """<?xml version="1.0" encoding="UTF-8"?>
<pmd xmlns="http://pmd.sourceforge.net/report/2.0.0" version="7.17.0">
<file name="/home/runner/work/openpojo/openpojo/src/main/java/com/example/Foo.java">
<violation beginline="11" endline="12" begincolumn="5" endcolumn="9" rule="EmptyCatchBlock" ruleset="Error Prone"
  externalInfoUrl="https://pmd.example/emptycatch" priority="3">
Avoid empty | catch blocks
</violation>
<violation beginline="40" endline="40" rule="UselessParentheses" priority="4">parens</violation>
</file>
</pmd>
"""

CPD = """<?xml version="1.0" encoding="UTF-8"?>
<pmd-cpd xmlns="https://pmd-code.org/schema/cpd-report">
   <duplication lines="5" tokens="110">
      <file line="9" endline="13" path="/w/src/main/java/com/example/Foo.java"/>
      <file line="50" endline="54" path="/w/src/main/java/com/example/Bar.java"/>
      <file line="70" endline="74" path="/w/src/main/java/com/example/Bar.java"/>
   </duplication>
   <duplication lines="3" tokens="100">
      <file line="1" path="/w/src/main/java/com/example/Baz.java"/>
      <file line="20" path="/w/src/main/java/com/example/Baz.java"/>
   </duplication>
</pmd-cpd>
"""

DIFF = """diff --git a/src/main/java/com/example/Foo.java b/src/main/java/com/example/Foo.java
index 1..2 100644
--- a/src/main/java/com/example/Foo.java
+++ b/src/main/java/com/example/Foo.java
@@ -9,0 +10,2 @@
+covered();
+++ notAHeader;
@@ -20 +30 @@
-old
+new
diff --git "a/src/main/java/com/example/\\303\\251.java" "b/src/main/java/com/example/\\303\\251.java"
--- "a/src/main/java/com/example/\\303\\251.java"
+++ "b/src/main/java/com/example/\\303\\251.java"
@@ -0,0 +1 @@
+class E {}
diff --git a/src/main/java/com/example/Gone.java b/src/main/java/com/example/Gone.java
--- a/src/main/java/com/example/Gone.java
+++ /dev/null
@@ -1,2 +0,0 @@
-x
-y
diff --git a/README.md b/README.md
--- a/README.md
+++ b/README.md
@@ -1 +1 @@
-a
+b
"""

FOO = "src/main/java/com/example/Foo.java"


class Files(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()

    def tearDown(self):
        shutil.rmtree(self.dir)

    def write(self, name, text):
        path = os.path.join(self.dir, name)
        with open(path, "w", encoding="utf-8") as stream:
            stream.write(text)
        return path


class ChangedLinesTest(Files):
    def test_added_lines_per_java_file(self):
        changed = pr_report.changed_lines(self.write("pr.diff", DIFF))
        self.assertEqual({FOO: {10, 11, 30}, "src/main/java/com/example/é.java": {1}}, changed)

    def test_an_added_line_starting_with_plus_plus_is_no_header(self):
        changed = pr_report.changed_lines(self.write("pr.diff", DIFF))
        self.assertIn(30, changed[FOO])

    def test_a_deleted_file_and_files_outside_the_sources_are_left_out(self):
        changed = pr_report.changed_lines(self.write("pr.diff", DIFF))
        self.assertNotIn("src/main/java/com/example/Gone.java", changed)
        self.assertNotIn("README.md", changed)


class ReadersTest(Files):
    def test_jacoco_counters_and_lines(self):
        coverage, lines = pr_report.read_jacoco(self.write("jacoco.xml", JACOCO))
        self.assertEqual([1, 2], coverage["totals"]["LINE"])
        self.assertEqual([1, 1], coverage["files"][FOO]["BRANCH"])
        self.assertEqual((2, 0, 1, 1), lines[FOO][11])

    def test_pmd_paths_become_repository_paths(self):
        findings = pr_report.read_pmd(self.write("pmd.xml", PMD))
        self.assertEqual([(FOO, 11, 3, "EmptyCatchBlock"), (FOO, 40, 4, "UselessParentheses")],
                         [finding[:4] for finding in findings])
        self.assertEqual(("Avoid empty | catch blocks", "https://pmd.example/emptycatch", "Error Prone", 12, 5, 9),
                         findings[0][4:])
        self.assertEqual(("parens", "", "", 40, 0, 0), findings[1][4:])

    def test_cpd_blocks_keep_their_line_count_and_copies(self):
        blocks = pr_report.read_cpd(self.write("cpd.xml", CPD))
        self.assertEqual(2, len(blocks))
        self.assertEqual(5, blocks[0][0])
        self.assertEqual((FOO, 9, 13), blocks[0][1][0])
        self.assertEqual(("src/main/java/com/example/Baz.java", 1, 1), blocks[1][1][0])


class FormattingTest(unittest.TestCase):
    def test_ranges(self):
        self.assertEqual("12, 15–17", pr_report.ranges([17, 12, 15, 16]))
        self.assertEqual("", pr_report.ranges([]))

    def test_changes(self):
        self.assertEqual("±0.00", pr_report.show_change(50.001, 50.0))
        self.assertEqual("-1.50", pr_report.show_change(48.5, 50.0))
        self.assertEqual("–", pr_report.show_change(None, 50.0))
        self.assertEqual("+1,200", pr_report.show_count_change(1300, 100))

    def test_leg_names_in_order(self):
        legs = ["jacoco-jdk27-deny", "jacoco-jdk8-standard", "jacoco-jdk17-no-opens", "jacoco-jdk17-standard",
                "jacoco-jdk21-windows"]
        self.assertEqual(["JDK 8", "JDK 17", "JDK 17 (no --add-opens)", "JDK 21 (Windows)",
                          "JDK 27 (final fields denied)"],
                         [pr_report.leg_name(leg) for leg in sorted(legs, key=pr_report.leg_order)])

    def test_a_report_that_fits_is_whole(self):
        self.assertEqual("a\n\n<sub>f</sub>\n", pr_report.fit(["a", ""], ["<sub>f</sub>"]))

    def test_a_long_report_is_cut_outside_any_details_block_and_keeps_its_footer(self):
        body = ["# Top", "", "kept", "", "<details><summary>x</summary>", ""] + ["| %d |" % i for i in range(500)] \
            + ["", "</details>", ""]
        text = pr_report.fit(body, ["<sub>f</sub>"], limit=500)
        self.assertLessEqual(len(text), 500)
        self.assertIn("kept", text)
        self.assertNotIn("<details>", text)
        self.assertTrue(text.endswith("<sub>f</sub>\n"))


class SectionsTest(Files):
    def sections(self, changed, baseline=None):
        coverage, lines = pr_report.read_jacoco(self.write("jacoco.xml", JACOCO))
        metrics = {"coverage": coverage, "size": {"classes": 1, "methods": 2, "lines": 3, "complexity": 3}}
        findings = pr_report.read_pmd(self.write("pmd.xml", PMD))
        blocks = pr_report.read_cpd(self.write("cpd.xml", CPD))
        text = pr_report.pr_section(metrics, baseline, lines, changed, findings, blocks, "https://gh/blob/sha")
        return "\n".join(text), metrics

    def test_changed_lines_branches_findings_and_duplication(self):
        text, _ = self.sections({FOO: {10, 11, 12, 13}})
        self.assertIn("| Changed lines covered | 66.67% (2 / 3) |", text)
        self.assertIn("| Changed branches covered | 50.00% (1 / 2) |", text)
        self.assertIn("| PMD findings on changed lines | 1 |", text)
        self.assertIn("| Duplicated blocks touching changed lines (CPD) | 1 |", text)
        self.assertIn("| `com/example/Foo.java` | 66.67% | – | 50.00% | 11 |", text)
        self.assertIn("| [`com/example/Foo.java:11`](https://gh/blob/sha/%s#L11) | "
                      "[EmptyCatchBlock](https://pmd.example/emptycatch) | 3 | Avoid empty \\| catch blocks |"
                      % FOO, text)

    def test_no_java_change(self):
        text, _ = self.sections({})
        self.assertIn("changes no Java code", text)

    def test_project_section_against_a_baseline(self):
        _, metrics = self.sections({})
        baseline = {"coverage": {"totals": {"LINE": [2, 2]}}, "size": {"classes": 1, "methods": 1}}
        text = "\n".join(pr_report.project_section(metrics, baseline))
        self.assertIn("| Line coverage | 66.67% (2 / 3) | 50.00% | +16.67 |", text)
        self.assertIn("| Methods | 2 | 1 | +1 |", text)
        self.assertIn("| Executable lines | 3 | – | – |", text)

    def test_project_section_lists_every_finding_most_serious_first(self):
        _, metrics = self.sections({})
        findings = pr_report.read_pmd(self.write("pmd.xml", PMD))
        text = "\n".join(pr_report.project_section(metrics, None, findings))
        self.assertIn("<details><summary>All PMD findings (2)</summary>", text)
        self.assertLess(text.index("EmptyCatchBlock"), text.index("UselessParentheses"))
        self.assertIn("| `com/example/Foo.java:40` | UselessParentheses | 4 | parens |", text)


class MutationSectionTest(Files):
    def test_the_gates_section_as_it_is(self):
        path = self.write("section.md", "## Mutation testing\n\n| a |\n")
        self.assertEqual(["## Mutation testing", "", "| a |", ""], pr_report.mutation_section(path, "failure"))

    def test_a_job_that_stopped_before_it_scored(self):
        for result in ("failure", "cancelled"):
            self.assertIn("PIT has no result", "\n".join(pr_report.mutation_section("missing.md", result)))

    def test_no_section_when_no_main_code_changed(self):
        self.assertEqual([], pr_report.mutation_section("missing.md", "success"))
        self.assertEqual([], pr_report.mutation_section(None, ""))


class SarifTest(Files):
    def test_findings_rules_levels_and_regions(self):
        findings = pr_report.read_pmd(self.write("pmd.xml", PMD))
        log = pr_report.sarif(findings, "7.17.0")
        run = log["runs"][0]
        self.assertEqual("2.1.0", log["version"])
        self.assertEqual({"name": "PMD", "version": "7.17.0"},
                         {key: run["tool"]["driver"][key] for key in ("name", "version")})
        rules = run["tool"]["driver"]["rules"]
        self.assertEqual(["EmptyCatchBlock", "UselessParentheses"], [rule["id"] for rule in rules])
        self.assertEqual("https://pmd.example/emptycatch", rules[0]["helpUri"])
        first, second = run["results"]
        self.assertEqual(("warning", "note"), (first["level"], second["level"]))
        location = first["locations"][0]["physicalLocation"]
        self.assertEqual(FOO, location["artifactLocation"]["uri"])
        self.assertEqual({"startLine": 11, "endLine": 12, "startColumn": 5}, location["region"])
        self.assertEqual({"startLine": 40, "endLine": 40}, second["locations"][0]["physicalLocation"]["region"])

    def test_no_findings_still_make_a_log(self):
        self.assertEqual([], pr_report.sarif([])["runs"][0]["results"])


class ScriptTest(Files):
    def test_writes_the_comment_the_summary_and_the_metrics(self):
        out = os.path.join(self.dir, "out")
        subprocess.run([sys.executable, os.path.join(HERE, "pr_report.py"),
                        "--jacoco", self.write("jacoco.xml", JACOCO), "--pmd", self.write("pmd.xml", PMD),
                        "--cpd", self.write("cpd.xml", CPD), "--diff", self.write("pr.diff", DIFF),
                        "--leg", "jacoco-jdk21-standard", "--sha", "abc", "--base-sha", "def", "--partial",
                        "--out", out], check=True)
        with open(os.path.join(out, "report.md"), encoding="utf-8") as stream:
            report = stream.read()
        with open(os.path.join(out, "metrics.json"), encoding="utf-8") as stream:
            metrics = json.load(stream)
        self.assertTrue(report.startswith(pr_report.MARKER + "\n> [!WARNING]"))
        self.assertIn("# PR Quality Report", report)
        self.assertIn("# Project Quality Report", report)
        self.assertEqual({"blocks": 2, "lines": 5 * 2 + 3 * 1}, metrics["cpd"])
        self.assertEqual({"total": 2, "priorities": {"3": 1, "4": 1}}, metrics["pmd"])
        self.assertTrue(os.path.exists(os.path.join(out, "summary.md")))
        with open(os.path.join(out, "pmd.sarif"), encoding="utf-8") as stream:
            self.assertEqual(2, len(json.load(stream)["runs"][0]["results"]))


if __name__ == "__main__":
    unittest.main()
