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
# Posts the code report as a new comment at the bottom of the pull request, then hides the earlier reports as
# outdated: the latest report is the one on show, and the earlier ones stay a click away. Needs GH_TOKEN with
# pull-requests: write and GITHUB_REPOSITORY.
set -euo pipefail

pr="$1"
report="$2"
marker='<!-- openpojo-pr-report -->'

if ! [[ "$pr" =~ ^[0-9]+$ ]]; then
  echo "::error::[$pr] is not a pull request number"
  exit 1
fi

# The marker is what finds the comment next time: put it first, once, whatever the file holds. A fork's CI writes its
# own report, so a zero-width space after each @ keeps the bot from mentioning, and notifying, anyone.
body="$(mktemp)"
{
  echo "$marker"
  grep -vF "$marker" "$report" | perl -CSD -pe 's/@(?=[A-Za-z0-9])/\@\x{200B}/g'
} > "$body"

# pr_report.py already fits the report in a comment; one that does not fit came from elsewhere, so it is not posted.
if [ "$(wc -m < "$body")" -gt 65000 ]; then
  echo "::error::The report is longer than a comment can hold"
  exit 1
fi

# The earlier reports still on show, found before posting so the new one is never among them. GraphQL names the
# Actions bot github-actions; the last 100 comments are enough, since every report before them was hidden then.
earlier="$(gh api graphql -F owner="${GITHUB_REPOSITORY%/*}" -F name="${GITHUB_REPOSITORY#*/}" -F pr="$pr" -f query='
  query($owner: String!, $name: String!, $pr: Int!) {
    repository(owner: $owner, name: $name) {
      pullRequest(number: $pr) {
        comments(last: 100) { nodes { id isMinimized body author { login } } }
      }
    }
  }' --jq ".data.repository.pullRequest.comments.nodes[]
    | select(.author.login == \"github-actions\" and (.isMinimized | not) and (.body | startswith(\"$marker\")))
    | .id")"

# Post first, hide after: the pull request always shows a report.
gh api -X POST "repos/$GITHUB_REPOSITORY/issues/$pr/comments" -F "body=@$body" --jq .html_url
for id in $earlier; do
  gh api graphql -F id="$id" -f query='
    mutation($id: ID!) {
      minimizeComment(input: {subjectId: $id, classifier: OUTDATED}) { minimizedComment { isMinimized } }
    }' --jq .data.minimizeComment.minimizedComment.isMinimized > /dev/null
done
