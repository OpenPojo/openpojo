#!/usr/bin/env python3
#
# Copyright (c) 2010-2027 Osman Shoukry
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
"""Tests for release-check.sh. Run: python3 -m unittest discover -s .github/scripts

Each test runs the script in a git repository of its own, with a stand-in for gh that answers the CI lookup and
keeps the arguments it was called with. No tag is made, and nothing reaches GitHub."""

import os
import shutil
import stat
import subprocess
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
SCRIPT = os.path.join(HERE, "release-check.sh")
UNRELEASED = "# Changelog\n\nAll notable changes.\n\n## Unreleased (1.0.0)\n\n### Fixed\n\n- A fix.\n"
DATED = UNRELEASED.replace("## Unreleased (1.0.0)", "## 1.0.0 (2026-12-28)")
GH = """#!/bin/sh
printf '%s\\n' "$*" >> "$GH_CALLS"
printf '%s' "$GH_ANSWER"
exit "$GH_EXIT"
"""


class ReleaseCheckTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, self.dir)
        self.repo = os.path.join(self.dir, "repo")
        os.mkdir(self.repo)
        bin_dir = os.path.join(self.dir, "bin")
        os.mkdir(bin_dir)
        gh = os.path.join(bin_dir, "gh")
        with open(gh, "w") as out:
            out.write(GH)
        os.chmod(gh, os.stat(gh).st_mode | stat.S_IXUSR)
        self.calls = os.path.join(self.dir, "gh-calls")
        # Nothing of the machine's own git configuration: no signing, no hooks, no other default branch. And none of
        # git's own variables: inside a hook GIT_DIR names the repository the hook runs for, not the one made here.
        inherited = {name: value for name, value in os.environ.items() if not name.startswith("GIT_")}
        self.env = dict(inherited, PATH=bin_dir + os.pathsep + os.environ["PATH"], GH_CALLS=self.calls,
                        GIT_CONFIG_GLOBAL=os.devnull, GIT_CONFIG_NOSYSTEM="1", GITHUB_REPOSITORY="OpenPojo/openpojo",
                        GIT_AUTHOR_NAME="t", GIT_AUTHOR_EMAIL="t@example.invalid",
                        GIT_COMMITTER_NAME="t", GIT_COMMITTER_EMAIL="t@example.invalid")
        self.git("init", "-q")
        self.git("symbolic-ref", "HEAD", "refs/heads/master")
        self.commit(UNRELEASED)
        self.on_master()

    def git(self, *args):
        return subprocess.run(("git",) + args, cwd=self.repo, env=self.env, check=True, universal_newlines=True,
                              stdout=subprocess.PIPE).stdout.strip()

    def commit(self, changelog):
        """A commit whose CHANGELOG.md is this text; the checkout stays on it."""
        with open(os.path.join(self.repo, "CHANGELOG.md"), "w") as out:
            out.write(changelog)
        self.git("add", "CHANGELOG.md")
        self.git("commit", "-q", "--allow-empty", "-m", "a commit")
        return self.git("rev-parse", "HEAD")

    def on_master(self):
        """What the checkout fetched as master is the commit checked out now."""
        self.git("update-ref", "refs/remotes/origin/master", "HEAD")

    def check(self, version, event, ci_run="52345483037", gh_status=0):
        """Runs the script on the commit checked out; ci_run is what the lookup of a passing CI run answers, and
        gh_status the status gh ends with."""
        env = dict(self.env, GITHUB_EVENT_NAME=event, GH_ANSWER=ci_run, GH_EXIT=str(gh_status))
        done = subprocess.run(["bash", SCRIPT, version], cwd=self.repo, env=env, universal_newlines=True,
                              stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        return done.returncode, done.stdout

    def passes(self, version, event, **more):
        code, output = self.check(version, event, **more)
        self.assertEqual(0, code, output)
        self.assertNotIn("::error::", output)

    def refused(self, version, event, because, **more):
        code, output = self.check(version, event, **more)
        self.assertEqual(1, code, output)
        self.assertIn("::error::", output)
        self.assertIn(because, output)

    def test_a_dry_run_of_the_unreleased_version_passes(self):
        self.passes("1.0.0", "workflow_dispatch")

    def test_a_dry_run_of_a_dated_version_passes(self):
        self.commit(DATED)
        self.on_master()
        self.passes("1.0.0", "workflow_dispatch")

    def test_a_tag_of_a_dated_version_passes(self):
        self.commit(DATED)
        self.on_master()
        self.passes("1.0.0", "push")

    def test_a_tag_is_refused_while_the_heading_says_unreleased(self):
        self.refused("1.0.0", "push", "[## Unreleased (1.0.0)]")

    def test_a_version_the_heading_does_not_name_is_refused(self):
        self.refused("1.0.1", "workflow_dispatch", "[## Unreleased (1.0.0)]")
        self.commit(DATED)
        self.on_master()
        self.refused("1.0.1", "push", "[## 1.0.0 (2026-12-28)]")
        self.refused("1.0.1", "workflow_dispatch", "[## 1.0.0 (2026-12-28)]")

    def test_a_version_is_compared_whole_and_its_dots_are_dots(self):
        self.commit(DATED.replace("## 1.0.0 (", "## 11.0.0 ("))
        self.on_master()
        self.refused("1.0.0", "push", "[## 11.0.0 (2026-12-28)]")
        self.commit(DATED.replace("## 1.0.0 (", "## 1x0.0 ("))
        self.on_master()
        self.refused("1.0.0", "push", "[## 1x0.0 (2026-12-28)]")
        self.commit(DATED.replace("## 1.0.0 (", "## 1.0.10 ("))
        self.on_master()
        self.refused("1.0.1", "push", "[## 1.0.10 (2026-12-28)]")

    def test_a_heading_without_a_whole_date_is_not_dated(self):
        for heading in ("## 1.0.0", "## 1.0.0 (2026-12)", "## 1.0.0 (soon)", "## 1.0.0 (2026-12-28) draft"):
            self.commit(DATED.replace("## 1.0.0 (2026-12-28)", heading))
            self.on_master()
            self.refused("1.0.0", "push", "[%s]" % heading)
            self.refused("1.0.0", "workflow_dispatch", "[%s]" % heading)

    def test_only_the_top_heading_counts(self):
        self.commit(DATED.replace("## 1.0.0 (2026-12-28)", "## Unreleased (1.1.0)\n\n## 1.0.0 (2026-12-28)"))
        self.on_master()
        self.refused("1.0.0", "push", "[## Unreleased (1.1.0)]")
        self.passes("1.1.0", "workflow_dispatch")

    def test_a_changelog_without_a_heading_is_refused(self):
        self.commit("# Changelog\n")
        self.on_master()
        self.refused("1.0.0", "workflow_dispatch", "[]")

    def test_a_candidate_has_no_section_to_look_for(self):
        self.passes("1.1.0-RC1", "push")
        self.passes("1.1.0-RC1", "workflow_dispatch")

    def test_a_commit_that_is_not_on_master_is_refused(self):
        master = self.git("rev-parse", "HEAD")
        side = self.commit(DATED)
        self.assertNotEqual(master, side)
        self.refused("1.0.0", "push", "%s is not on master" % side)
        self.refused("1.0.0", "workflow_dispatch", "%s is not on master" % side)
        self.refused("1.1.0-RC1", "push", "%s is not on master" % side)

    def test_a_tag_named_like_the_branch_does_not_stand_in_for_master(self):
        side = self.commit(DATED)
        self.git("tag", "origin/master", side)
        self.refused("1.0.0", "push", "%s is not on master" % side)

    def test_an_older_commit_of_master_passes(self):
        older = self.git("rev-parse", "HEAD")
        self.commit(UNRELEASED + "- Another fix.\n")
        self.on_master()
        self.git("checkout", "-q", older)
        self.passes("1.0.0", "workflow_dispatch")

    def test_a_checkout_that_did_not_fetch_master_is_refused(self):
        self.git("update-ref", "-d", "refs/remotes/origin/master")
        self.refused("1.0.0", "push", "is not on master")

    def test_a_commit_ci_has_not_passed_on_is_refused(self):
        commit = self.git("rev-parse", "HEAD")
        self.refused("1.0.0", "workflow_dispatch", "CI has not passed on %s" % commit, ci_run="")
        self.refused("1.0.0", "push", "CI has not passed on %s" % commit, ci_run="")
        self.refused("1.1.0-RC1", "push", "CI has not passed on %s" % commit, ci_run="")

    def test_a_lookup_that_fails_is_refused_whatever_it_printed(self):
        code, output = self.check("1.0.0", "workflow_dispatch", gh_status=1)
        self.assertNotEqual(0, code, output)
        self.assertNotIn("passed on it", output)

    def test_the_lookup_asks_for_the_passing_ci_run_of_the_push_of_this_commit(self):
        commit = self.git("rev-parse", "HEAD")
        self.passes("1.0.0", "workflow_dispatch")
        with open(self.calls) as calls:
            call = calls.read().split("\n")[0]
        asked = call.split(" ")
        self.assertEqual(["run", "list"], asked[:2])
        for flag, value in (("-R", "OpenPojo/openpojo"), ("--workflow", "ci.yml"), ("--branch", "master"),
                            ("--event", "push"), ("--commit", commit), ("--status", "success"),
                            ("--json", "databaseId")):
            self.assertEqual(value, asked[asked.index(flag) + 1], flag)
        self.assertIn("--jq .[0].databaseId // empty", call)

    def test_the_version_is_needed(self):
        code, output = self.check("", "workflow_dispatch")
        self.assertNotEqual(0, code, output)


if __name__ == "__main__":
    unittest.main()
