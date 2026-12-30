#!/usr/bin/env bash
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
#
# Usage: release-check.sh <version>
#
# The Release workflow runs this before it builds anything: a tag alone must not decide what is published, and a
# pushed openpojo-* tag can be neither moved nor deleted. It fails unless the commit checked out is on master, CI
# passed on it, and the CHANGELOG's top heading names the version. Run it in a checkout that fetched all of master
# (fetch-depth: 0). Needs GITHUB_EVENT_NAME (push for a tag's run; anything else is a dry run), GITHUB_REPOSITORY
# and GH_TOKEN with actions: read.
#
# A tag's run uses this file as the tagged commit has it, so a mistake here cannot be fixed for that tag:
# test_release_check.py runs both paths, the tag's and the dry run's.
set -euo pipefail

version="${1:?Usage: release-check.sh <version>}"
commit="$(git rev-parse HEAD)"

# The branch by its full name: a tag named origin/master would otherwise be read in its place.
if ! git merge-base --is-ancestor "$commit" refs/remotes/origin/master; then
  echo "::error::$commit is not on master"
  exit 1
fi

# The run that tested the commit when it was pushed as master's head. A pull request's run does not count: it tested
# the commit merged into another base, and a pull request's own commits never were master's head.
run="$(gh run list -R "$GITHUB_REPOSITORY" --workflow ci.yml --branch master --event push --commit "$commit" \
  --status success --limit 1 --json databaseId --jq '.[0].databaseId // empty')"
if [ -z "$run" ]; then
  echo "::error::CI has not passed on $commit: no successful run of ci.yml for its push to master"
  exit 1
fi

# A tag needs its section dated, as in "## 1.0.0 (2026-12-28)". A dry run also takes "## Unreleased (1.0.0)", the
# section before it is dated. A version with a suffix, a release candidate, has no section.
heading="$(grep -m 1 '^## ' CHANGELOG.md || true)"
dated='^## ([^ ]+) \([0-9]{4}-[0-9]{2}-[0-9]{2}\)$'
if ! [[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "$version is a release candidate: it has no section in the CHANGELOG"
elif [[ "$heading" =~ $dated ]] && [ "${BASH_REMATCH[1]}" = "$version" ]; then
  echo "The CHANGELOG's top heading is [$heading]"
elif [ "$GITHUB_EVENT_NAME" != push ] && [ "$heading" = "## Unreleased ($version)" ]; then
  echo "The CHANGELOG's top heading is [$heading], which is enough for a dry run"
else
  echo "::error::The CHANGELOG's top heading is [$heading]: it does not name $version, or a tag found it undated"
  exit 1
fi
echo "$commit is on master and CI run $run passed on it"
