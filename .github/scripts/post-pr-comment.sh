#!/usr/bin/env bash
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
# Usage: post-pr-comment.sh <pr-number> <report.md>
#
# Posts the code report as a new comment at the bottom of the pull request, then deletes the report comments posted
# before it, so a pull request carries one report, always the latest one. Needs GH_TOKEN with pull-requests: write and
# GITHUB_REPOSITORY.
set -euo pipefail

pr="$1"
report="$2"
marker='<!-- openpojo-pr-report -->'

if ! [[ "$pr" =~ ^[0-9]+$ ]]; then
  echo "::error::[$pr] is not a pull request number"
  exit 1
fi

# The marker is what finds the comment next time: put it first, once, whatever the file holds.
body="$(mktemp)"
{ echo "$marker"; grep -vF "$marker" "$report" | head -c 64000; } > "$body"

# The earlier reports, found before posting so the new one is never among them.
earlier="$(gh api --paginate "repos/$GITHUB_REPOSITORY/issues/$pr/comments" \
  --jq ".[] | select(.user.login == \"github-actions[bot]\" and (.body | startswith(\"$marker\"))) | .id")"

# Post first, delete after: the pull request is never without a report.
gh api -X POST "repos/$GITHUB_REPOSITORY/issues/$pr/comments" -F "body=@$body" --jq .html_url
for id in $earlier; do
  gh api -X DELETE "repos/$GITHUB_REPOSITORY/issues/comments/$id"
done
