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
import shutil
import subprocess
import sys
import tempfile
import unittest

import mutation_report

HERE = os.path.dirname(os.path.abspath(__file__))

MUTATIONS = """<?xml version="1.0" encoding="UTF-8"?>
<mutations partial="true">
<mutation detected='true' status='KILLED' numberOfTestsRun='2'><sourceFile>Foo.java</sourceFile>
<mutatedClass>com.example.Foo</mutatedClass><mutatedMethod>bar</mutatedMethod><methodDescription>()I</methodDescription>
<lineNumber>10</lineNumber><mutator>org.pitest.mutationtest.engine.gregor.mutators.MathMutator</mutator>
<indexes><index>3</index></indexes><blocks><block>0</block></blocks><killingTest>com.example.FooTest.bar</killingTest>
<description>Replaced integer addition with subtraction</description></mutation>
<mutation detected='false' status='SURVIVED' numberOfTestsRun='1'><sourceFile>Foo.java</sourceFile>
<mutatedClass>com.example.Foo$Inner</mutatedClass><mutatedMethod>baz</mutatedMethod>
<methodDescription>()Z</methodDescription><lineNumber>11</lineNumber>
<mutator>org.pitest.mutationtest.engine.gregor.mutators.returns.BooleanTrueReturnValsMutator</mutator>
<indexes><index>1</index></indexes><blocks><block>0</block></blocks><killingTest/>
<description>replaced boolean | return with true</description></mutation>
<mutation detected='false' status='NO_COVERAGE' numberOfTestsRun='0'><sourceFile>Foo.java</sourceFile>
<mutatedClass>com.example.Foo</mutatedClass><mutatedMethod>qux</mutatedMethod><methodDescription>()V</methodDescription>
<lineNumber>12</lineNumber><mutator>org.pitest.mutationtest.engine.gregor.mutators.VoidMethodCallMutator</mutator>
<indexes><index>1</index></indexes><blocks><block>0</block></blocks><killingTest/>
<description>removed call to run</description></mutation>
<mutation detected='true' status='TIMED_OUT' numberOfTestsRun='1'><sourceFile>Foo.java</sourceFile>
<mutatedClass>com.example.Foo</mutatedClass><mutatedMethod>loop</mutatedMethod>
<methodDescription>()V</methodDescription>
<lineNumber>40</lineNumber><mutator>org.pitest.mutationtest.engine.gregor.mutators.ConditionalsBoundaryMutator</mutator>
<indexes><index>1</index></indexes><blocks><block>0</block></blocks><killingTest/>
<description>changed conditional boundary</description></mutation>
</mutations>
"""

FOO = "src/main/java/com/example/Foo.java"


class Files(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()

    def tearDown(self):
        shutil.rmtree(self.dir)

    def write(self, name, text):
        path = os.path.join(self.dir, name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as stream:
            stream.write(text)
        return path

    def mutants(self):
        return mutation_report.read_mutations(self.write("mutations.xml", MUTATIONS))


class ReadTest(Files):
    def test_mutants_with_their_file_status_and_killing_test(self):
        mutants = self.mutants()
        self.assertEqual([(FOO, 10, "KILLED", True), (FOO, 11, "SURVIVED", False), (FOO, 12, "NO_COVERAGE", False),
                          (FOO, 40, "TIMED_OUT", True)], [mutant[:4] for mutant in mutants])
        self.assertEqual(("MathMutator", "Replaced integer addition with subtraction", "bar",
                          "com.example.FooTest.bar"), mutants[0][4:])
        self.assertEqual("", mutants[1].test)

    def test_counts(self):
        self.assertEqual({"mutants": 4, "covered": 3, "killed": 2}, mutation_report.counts(self.mutants()))

    def test_an_empty_run(self):
        mutants = mutation_report.read_mutations(self.write("empty.xml", "<mutations/>"))
        self.assertEqual([], mutants)
        self.assertIn("| Mutation score | – |", mutation_report.summary(mutants))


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

    def test_statuses_pit_reports_rarely(self):
        mutant = mutation_report.Mutant(FOO, 1, "NON_VIABLE", True, "M", "d", "m", "")
        statuses = [mutation_report.mutation_elements([mutant._replace(status=status)], {FOO: "x"}.get)
                    ["files"][FOO]["mutants"][0]["status"] for status in ("NON_VIABLE", "RUN_ERROR", "STARTED")]
        self.assertEqual(["CompileError", "RuntimeError", "RuntimeError"], statuses)


class SummaryTest(Files):
    def test_scores_statuses_and_files_with_mutants_no_test_killed(self):
        text = mutation_report.summary(self.mutants(), "abcdef1234567")
        self.assertIn("| Mutation score | 50.00% (2 / 4) |", text)
        self.assertIn("| Test strength | 66.67% (2 / 3) |", text)
        self.assertIn("| no coverage | 1 |", text)
        self.assertIn("| timed out | 1 |", text)
        self.assertIn("| `com/example/Foo.java` | 2 |", text)
        self.assertIn("<sub>Commit abcdef1234.</sub>", text)


class ScriptTest(Files):
    def test_writes_the_dashboard_report_and_the_summary(self):
        out = os.path.join(self.dir, "out")
        self.write(FOO, "\n" * 9 + "    return a + b;\n")
        subprocess.run([sys.executable, os.path.join(HERE, "mutation_report.py"),
                        "--mutations", self.write("mutations.xml", MUTATIONS), "--sha", "abc", "--out", out],
                       check=True, cwd=self.dir)
        with open(os.path.join(out, "mutation.json"), encoding="utf-8") as stream:
            self.assertEqual(4, len(json.load(stream)["files"][FOO]["mutants"]))
        with open(os.path.join(out, "summary.md"), encoding="utf-8") as stream:
            self.assertIn("# Mutation testing (PIT)", stream.read())


if __name__ == "__main__":
    unittest.main()
