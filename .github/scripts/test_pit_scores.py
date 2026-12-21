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
"""Tests for pit_scores.py. Run: python3 -m unittest discover -s .github/scripts"""

import os
import shutil
import tempfile
import unittest

import pit_scores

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



def page(states, texts=()):
    """PIT's page for a file of 41 lines: the state of each line that holds code, and the text of some."""
    return "<table>\n" + "".join("""<tr>
<td class='%s'>
<a name='org.pitest.mutationtest.report.html.SourceFile@11e24688_%d'/>
%d
</td>
<td class='survived'>
<span class='pop'><a href='#group_%d'>1</a><span>1. bar : removed call &rarr; SURVIVED<br/></span></span>
</td>
<td class='%s'><pre><span  class='survived'>%s</span></pre></td></tr>
""" % (states.get(line, "na"), line, line, line, states.get(line, "na"), dict(texts).get(line, "  code"))
                                 for line in range(1, 42)) + "</table>\n"


PAGE = page({10: "covered", 11: "covered", 12: "uncovered", 40: "covered"})

# What `javap -c -l -p` prints for each class of Foo.java.
LISTINGS = {"Foo": """Compiled from "Foo.java"
public final class com.example.Foo<T extends java.lang.Object> {
  private final int size;

  public com.example.Foo();
    LineNumberTable:
      line 9: 0

  int bar(java.util.Map<java.lang.String, java.lang.Integer>, int) throws java.io.IOException;
    Code:
         0: aload_0
         1: invokevirtual #7                  // Method size:()I
         4: ireturn
    LineNumberTable:
      line 10: 0
      line 10: 8
    LocalVariableTable:
      Start  Length  Slot  Name   Signature
          0      35     0  this   Lcom/example/Foo;

  void qux();
    LineNumberTable:
      line 12: 0
      line 40: 4

  private static void lambda$qux$0();
    LineNumberTable:
      line 13: 0

  static {};
    LineNumberTable:
      line 8: 0
      line 40: 2
}
""", "Foo$Inner": """Compiled from "Foo.java"
class com.example.Foo$Inner {
  com.example.Foo$Inner(com.example.Foo);
    LineNumberTable:
      line 11: 0

  boolean baz();
    LineNumberTable:
      line 11: 0
}
"""}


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
        return pit_scores.read_mutations(self.write("mutations.xml", MUTATIONS))

    def report(self, html=PAGE):
        """A PIT report directory for Foo.java."""
        self.write("report/mutations.xml", MUTATIONS)
        return os.path.dirname(os.path.dirname(self.write("report/com.example/Foo.java.html", html)))

    def classes(self):
        """target/classes as javap is asked for it: the files only have to be there."""
        for name in LISTINGS:
            self.write("classes/com/example/%s.class" % name, "")
        return os.path.join(self.dir, "classes")

    def exceptions(self, text):
        return pit_scores.read_exceptions(self.write("exceptions.txt", text))

    def without(self, text):
        """The mutants and lines left once the exceptions in the text are out."""
        def read_class(class_file):
            return LISTINGS[os.path.basename(class_file)[:-len(".class")]]
        mutants, lines = pit_scores.without_exceptions(
            self.mutants(), pit_scores.read_lines(self.report()), self.exceptions(text), self.classes(), read_class)
        return [mutant.line for mutant in mutants], sorted(lines[FOO])


class ReadTest(Files):
    def test_mutants_with_their_class_file_status_and_killing_test(self):
        mutants = self.mutants()
        self.assertEqual([(FOO, 10, "KILLED", True), (FOO, 11, "SURVIVED", False), (FOO, 12, "NO_COVERAGE", False),
                          (FOO, 40, "TIMED_OUT", True)], [mutant[:4] for mutant in mutants])
        self.assertEqual(("MathMutator", "Replaced integer addition with subtraction", "bar",
                          "com.example.FooTest.bar", "com.example.Foo"), mutants[0][4:])
        self.assertEqual("", mutants[1].test)
        self.assertEqual("com.example.Foo$Inner", mutants[1].owner)

    def test_lines_with_code_and_whether_a_test_ran_them(self):
        self.assertEqual({FOO: {10: True, 11: True, 12: False, 40: True}}, pit_scores.read_lines(self.report()))

    def test_a_private_class_that_is_never_constructed_does_not_count(self):
        texts = {10: "  private static final class Instance {", 11: "  private enum State {",
                 12: "  private Foo() {", 13: "  static class Open {"}
        read = pit_scores.read_lines(self.report(page({line: "uncovered" for line in texts}, texts)))
        self.assertEqual({FOO: {12: False, 13: False}}, read)
        read = pit_scores.read_lines(self.report(page({line: "covered" for line in texts}, texts)))
        self.assertEqual({FOO: {10: True, 11: True, 12: True, 13: True}}, read)

    def test_a_page_in_another_format_is_refused(self):
        for other in ("<table>other HTML</table>", PAGE.replace("'uncovered'", "'partial'"),
                      PAGE.replace("_12'", "_13'")):
            with self.assertRaises(SystemExit) as refused:
                pit_scores.read_lines(self.report(other))
            self.assertIn("could not be read", str(refused.exception))

    def test_a_mutant_in_a_file_without_a_page_is_refused(self):
        report = self.report()
        os.remove(os.path.join(report, "com.example", "Foo.java.html"))
        with self.assertRaises(SystemExit) as refused:
            pit_scores.read_report(report)
        self.assertIn("no page for " + FOO, str(refused.exception))


class ScoresTest(Files):
    def test_the_three_numbers(self):
        scores = pit_scores.scores(self.mutants(), pit_scores.read_lines(self.report()))
        self.assertEqual({"line": (3, 4), "mutation": (2, 4), "strength": (2, 3)}, scores)

    def test_nothing_to_score(self):
        self.assertEqual({"line": (0, 0), "mutation": (0, 0), "strength": (0, 0)}, pit_scores.scores([], {}))
        self.assertFalse(pit_scores.below((0, 0), 98))
        self.assertEqual("–", pit_scores.ratio((0, 0)))

    def test_a_score_at_the_minimum_is_not_below_it(self):
        self.assertFalse(pit_scores.below((49, 50), 98))
        self.assertTrue(pit_scores.below((979, 1000), 98))
        self.assertTrue(pit_scores.below((9, 10), 98))


class ExceptionsTest(Files):
    def test_entries_with_their_reasons(self):
        self.assertEqual([("com.example.Foo", None, "runs only on JDK 8"),
                          ("com.example.Foo$Inner", "<init>", "a: b # c")],
                         self.exceptions("# comment\n\ncom.example.Foo: runs only on JDK 8\n"
                                         "com.example.Foo$Inner#<init>: a: b # c\n"))

    def test_an_entry_without_a_reason_is_refused(self):
        for text in ("com.example.Foo", "com.example.Foo:", "com.example.Foo#bar:  ", "com.example.* : why"):
            with self.assertRaises(SystemExit) as refused:
                self.exceptions("# first\n" + text)
            self.assertIn("exceptions.txt:2", str(refused.exception))

    def test_a_class_leaves_out_its_nested_classes_too(self):
        self.assertEqual(([], []), self.without("com.example.Foo: why"))

    def test_a_nested_class_leaves_out_only_itself(self):
        self.assertEqual(([10, 12, 40], [10, 12, 40]), self.without("com.example.Foo$Inner: why"))

    def test_a_method_leaves_out_its_mutants_and_the_lines_only_it_has(self):
        # The static initializer has code on line 40 too, so that line still counts.
        self.assertEqual(([10, 11, 40], [10, 11, 40]), self.without("com.example.Foo#qux: why"))

    def test_a_methods_lambdas_are_part_of_it(self):
        entries = self.exceptions("com.example.Foo#qux: why\ncom.example.Foo#<init>: why\n")
        for method, left_out in (("lambda$qux$0", True), ("lambda$new$1", True), ("lambda$static$2", False),
                                 ("lambda$bar$3", False), ("qux2", False)):
            self.assertEqual(left_out, pit_scores.exception_for(entries, "com.example.Foo", method) is not None, method)
        self.assertIsNone(pit_scores.exception_for(entries, "com.example.Foo$Inner", "qux"))
        self.assertIsNone(pit_scores.exception_for(self.exceptions("com.example.Foo: why"), "com.example.Food", "bar"))

    def test_an_entry_that_names_nothing_in_the_build_is_refused(self):
        for entry in ("com.example.Gone", "com.example.Foo$Gone", "com.example.Foo#gone"):
            with self.assertRaises(SystemExit) as refused:
                self.without(entry + ": why")
            self.assertIn(entry, str(refused.exception))

    def test_methods_of_a_class_listing(self):
        methods = pit_scores.class_methods("com.example.Foo", LISTINGS["Foo"])
        self.assertEqual({"<init>": {9}, "bar": {10}, "qux": {12, 40}, "lambda$qux$0": {13}, "<clinit>": {8, 40}},
                         methods)


class FormattingTest(unittest.TestCase):
    def test_a_table_cell_keeps_generics_and_bars(self):
        self.assertEqual("&lt;init&gt; a \\| b", pit_scores.cell("<init> a | b"))

    def test_annotations(self):
        self.assertEqual("::error::50%25%0Anext", pit_scores.annotation("50%\nnext"))
        self.assertEqual("::error file=a%2Cb.java,line=3::x", pit_scores.annotation("x", "a,b.java", 3))


if __name__ == "__main__":
    unittest.main()
