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
"""Tests for mutation_report.py. Run: python3 -m unittest discover -s .github/scripts"""

import json
import os
import subprocess
import sys
import unittest

import mutation_report
import pit_scores
from test_pit_scores import FOO, Files

HERE = os.path.dirname(os.path.abspath(__file__))


class MutationElementsTest(Files):
    def test_mutants_as_a_mutation_testing_elements_report(self):
        source = "\n" * 9 + "    return a + b;\n" + "x\n" * 30
        report = mutation_report.mutation_elements(self.mutants(), {FOO: source}.get)
        self.assertEqual("1", report["schemaVersion"])
        self.assertEqual({"high": 80, "low": 60}, report["thresholds"])
        entry = report["files"][FOO]
        self.assertEqual(("java", source), (entry["language"], entry["source"]))
        self.assertEqual(["Killed", "Survived", "NoCoverage", "Timeout"],
                         [mutant["status"] for mutant in entry["mutants"]])
        self.assertEqual({"id": "1", "mutatorName": "MathMutator", "status": "Killed",
                          "description": "Replaced integer addition with subtraction",
                          "killedBy": ["com.example.FooTest.bar"],
                          "location": {"start": {"line": 10, "column": 5}, "end": {"line": 10, "column": 18}}},
                         entry["mutants"][0])
        self.assertNotIn("killedBy", entry["mutants"][1])

    def test_a_file_that_cannot_be_read_is_left_out(self):
        self.assertEqual({}, mutation_report.mutation_elements(self.mutants(), lambda path: None)["files"])

    def test_a_line_past_the_end_still_gets_a_valid_location(self):
        location = mutation_report.mutation_elements(self.mutants(), {FOO: ""}.get)["files"][FOO]["mutants"][0][
            "location"]
        self.assertEqual({"start": {"line": 10, "column": 1}, "end": {"line": 10, "column": 2}}, location)

    def test_a_mutant_an_exception_leaves_out_is_ignored_with_the_reason(self):
        report = mutation_report.mutation_elements(self.mutants(), {FOO: "x"}.get,
                                                   self.exceptions("com.example.Foo#bar: the reason"))
        first, second = report["files"][FOO]["mutants"][:2]
        self.assertEqual(("Ignored", "the reason"), (first["status"], first["statusReason"]))
        self.assertNotIn("killedBy", first)
        self.assertEqual("Survived", second["status"])

    def test_statuses_pit_reports_rarely(self):
        mutant = pit_scores.Mutant(FOO, 1, "NON_VIABLE", True, "M", "d", "m", "")
        statuses = [mutation_report.mutation_elements([mutant._replace(status=status)], {FOO: "x"}.get)
                    ["files"][FOO]["mutants"][0]["status"] for status in ("NON_VIABLE", "RUN_ERROR", "STARTED")]
        self.assertEqual(["CompileError", "RuntimeError", "RuntimeError"], statuses)


class SummaryTest(Files):
    def summary(self, floors, left_out=0):
        scores = pit_scores.scores(self.mutants(), pit_scores.read_pages(self.report()))
        return mutation_report.summary(self.mutants(), scores, floors, left_out, "abcdef1234567")

    def test_scores_floors_statuses_and_files_with_mutants_no_test_killed(self):
        text = self.summary({"line": 80, "mutation": 49.9, "strength": 66.5}, left_out=3)
        self.assertIn("| Line coverage | 75.00% (3 / 4) ❌ | 80% |", text)
        self.assertIn("| Mutation coverage | 50.00% (2 / 4) | 49.9% |", text)
        self.assertIn("| Test strength | 66.67% (2 / 3) | 66.5% |", text)
        self.assertIn("| no coverage | 1 |", text)
        self.assertIn("| timed out | 1 |", text)
        self.assertIn("| left out by `.github/pit-exceptions.txt` | 3 |", text)
        self.assertIn("| `com/example/Foo.java` | 2 |", text)
        self.assertIn("<sub>Commit abcdef1234.</sub>", text)
        self.assertNotIn("can go up", text)

    def test_floors_that_can_go_up(self):
        self.assertIn("can go up: line coverage to 74.9%, test strength to 66.5%.",
                      self.summary({"line": 70, "mutation": 49.9, "strength": 60}))
        self.assertNotIn("can go up", self.summary({"line": 74.9, "mutation": 49.9, "strength": 66.5}))

    def test_an_empty_run(self):
        text = mutation_report.summary([], pit_scores.scores([], {}), {"line": 90})
        self.assertIn("| Mutation coverage | – | – |", text)
        self.assertIn("| Line coverage | – | 90% |", text)


class ScriptTest(Files):
    def run_script(self, *floors):
        """Runs the script on a report of 75% line coverage, 50% mutation coverage and 66.67% test strength."""
        self.write(FOO, "\n" * 9 + "    return a + b;\n")
        return subprocess.run([sys.executable, os.path.join(HERE, "mutation_report.py"), "--report", self.report(),
                               "--exceptions", self.write("exceptions.txt", "# none\n"), "--sha", "abc",
                               "--out", os.path.join(self.dir, "out")] + list(floors),
                              cwd=self.dir, env=dict(os.environ, JAVA_HOME=self.java_home()),
                              stdout=subprocess.PIPE, encoding="utf-8")

    def assert_reports_written(self):
        with open(os.path.join(self.dir, "out", "mutation.json"), encoding="utf-8") as stream:
            self.assertEqual(4, len(json.load(stream)["files"][FOO]["mutants"]))
        with open(os.path.join(self.dir, "out", "summary.md"), encoding="utf-8") as stream:
            self.assertIn("# Mutation testing (PIT)", stream.read())

    def test_passes_at_its_floors_and_writes_both_reports(self):
        done = self.run_script("--line-floor", "75", "--mutation-floor", "50", "--strength-floor", "66.6")
        self.assertEqual((0, ""), (done.returncode, done.stdout))
        self.assert_reports_written()

    def test_fails_under_a_floor_and_still_writes_both_reports(self):
        done = self.run_script("--line-floor", "75", "--mutation-floor", "50.1", "--strength-floor", "66.6")
        self.assertEqual(1, done.returncode)
        self.assertEqual("::error::Mutation coverage is 50.00%25 (2 / 4), under its floor of 50.1%25\n", done.stdout)
        self.assert_reports_written()


if __name__ == "__main__":
    unittest.main()
