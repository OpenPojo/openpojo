# Releasing OpenPojo

The [Release workflow](.github/workflows/release.yml) builds, signs and uploads a release to Maven Central, creates
its GitHub release and publishes its documentation site, [openpojo.com](https://openpojo.com). These are the steps
around it, in order. Each run first checks its commit and runs the tests, with no secret; then it waits in the
`release` environment for its reviewer, oshoukry, to approve the job that signs.

Set the version in your shell first; the commands below use it:

```bash
V=1.0.0
```

## 1. Before the tag

1. **Date the CHANGELOG** in a pull request: `## Unreleased (1.0.0)` becomes `## 1.0.0 (YYYY-MM-DD)`, the day you
   tag. The install snippets and the upgrade guide show the new version, and for a minor the README's "What is new"
   says what it brings:

   ```bash
   git grep -n -E -e '<version>[0-9]|openpojo:[0-9]|openpojo-[0-9]+\.[0-9]|`[0-9]+\.[0-9]+\.[0-9]+`|V=[0-9]' \
     -e 'new in [0-9]|md#[0-9]' -- README.md docs/pages
   ```

   The pom stays at its `-SNAPSHOT`: the workflow sets the version. Merge the pull request.
2. **Check master is green**: CI and Docs on the merge commit.

   ```bash
   git fetch origin
   gh run list --workflow ci.yml --event push --commit $(git rev-parse origin/master)
   gh run list --workflow docs.yml --event push --commit $(git rev-parse origin/master)
   ```

3. **Dry run**, from the Actions tab (Release, Run workflow) or:

   ```bash
   gh workflow run release.yml --ref master -f version=$V
   ```

   A run started by hand never uploads; only a tag publishes. The run is titled "Dry run of 1.0.0". Its first job,
   "Check and test 1.0.0", needs no approval and stops the run unless the commit is on master, CI passed on it (step
   2) and the CHANGELOG's top heading is `## 1.0.0 (YYYY-MM-DD)` or, for a dry run only, `## Unreleased (1.0.0)`;
   a version with a suffix has no section and skips that test. Then it builds and runs the tests with the release
   profile, unsigned. Once it has passed, the job "Dry run of 1.0.0" waits: on the run's page, press Review
   deployments, tick `release`, then Approve and deploy. Once it is green, check that its artifact holds the jar,
   sources, Javadoc and pom, each with an `.asc` signature:

   ```bash
   R=$(gh run list --workflow release.yml --event workflow_dispatch --branch master --limit 1 \
     --json databaseId -q '.[0].databaseId')
   rm -rf /tmp/openpojo-$V && gh run download $R -n openpojo-$V-bundle -D /tmp/openpojo-$V \
     && unzip -l /tmp/openpojo-$V/central-bundle.zip
   ```

## 2. The tag

Tag the commit the dry run built. It stops instead of tagging unless `R` is a passing dry run of `V` on master, CI
and Docs passed on that commit, and its CHANGELOG dates `V`, as in `## 1.0.0 (2026-12-28)` (a release candidate,
any version with a suffix, has no section). Release runs take turns, and one that still runs its first job or waits
for approval holds the tag's run back. So first cancel any that still runs and reject any that waits
(`gh run list --workflow release.yml --status in_progress`, then the same with `--status waiting`; on its page,
Cancel workflow, or Review deployments, Reject):

```bash
git fetch origin
Q='select(.conclusion == "success" and .event == "workflow_dispatch" and .headBranch == "master")'
C=$(gh run view "${R:?set R to the dry run}" --json conclusion,event,headBranch,headSha,jobs \
  -q "$Q | select(any(.jobs[]; .name == \"Dry run of ${V:?}\")) | .headSha")
CI=$(gh run list --workflow ci.yml --event push --commit "${C:?R is not a passing dry run of V}" --limit 1 \
  --json conclusion -q '.[0].conclusion')
DOCS=$(gh run list --workflow docs.yml --event push --commit "${C:?}" --limit 1 --json conclusion -q '.[0].conclusion')
DATED=$(git show "${C:?}:CHANGELOG.md" | grep -F "## $V (" | grep -cE '^## [^ ]+ \([0-9]{4}-[0-9]{2}-[0-9]{2}\)')
echo "$V" | grep -qE '^[0-9]+\.[0-9]+\.[0-9]+$' || DATED=candidate
if [ "$CI" = success ] && [ "$DOCS" = success ] && [ "${DATED:-0}" != 0 ]; then
  git tag -a "openpojo-${V:?}" -m "OpenPojo $V" "$C" && git push origin "openpojo-$V"
else
  echo "Not tagging: dry run ${R:-unset}, commit ${C:-none}, CI ${CI:-none}, Docs ${DOCS:-none}, dated ${DATED:-no}"
fi
```

A CI or Docs run that shows `cancelled` was stopped by a newer push to master: once the newer run has finished,
re-run it from its page, or dry-run the newer commit. A pushed `openpojo-*` tag can't be moved or deleted (ruleset
"release tags"), so a wrong one costs its version number. The tag's run makes the same check as the dry run, and
for a tag the CHANGELOG's top heading has to be the dated one; a tag it refuses for its commit or its CHANGELOG is
such a wrong one. The run is titled "Publish openpojo-1.0.0". Approving this run is the last point where you can
stop: it uploads and publishes, and Maven Central never changes or removes a version. Once it shows on the Actions
tab and its first job has passed, approve it as for the dry run; if another Release run queued after it and
cancelled it, re-run it from its page:

```bash
gh run list --workflow release.yml --event push --branch "openpojo-$V"
```

Its three jobs:

- **Check and test openpojo-$V** has no secret and needs no approval. It runs the check
  ([release-check.sh](.github/scripts/release-check.sh)), sets the pom to the version and runs the tests with the
  release profile, unsigned.
- **Publish openpojo-$V to Maven Central**, once that has passed and you have approved it, sets the pom to the
  version, its `<scm>` tag and its build timestamp, builds again without running the tests, signs and uploads to
  Central, which publishes it on its own (`autoPublish`). It keeps the signed bundle as an artifact, attests the jars,
  and creates the GitHub release `openpojo-$V` with the three jars and notes listing the pull requests merged since
  the last tag.
- **Publish the site**, once that succeeds, and only for a version without a suffix: builds the Javadoc and the site
  from the tag, and mike commits it to the `gh-pages` branch as the minor, `1.0` for 1.0.0 and 1.0.1. The newest minor
  also becomes `stable`, which openpojo.com opens. GitHub Pages then serves the branch.

## 3. Checks afterwards

1. **Central** has the jar. This can take a while after the run; the
   [Central Portal](https://central.sonatype.com/publishing/deployments) shows how far the deployment got.

   ```bash
   curl -sI https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar | head -1
   ```

2. **The attestation** says the jar on Central is the one the tag's run built, not a dry run:

   ```bash
   rm -f /tmp/openpojo-$V.jar \
     && curl -sf -o /tmp/openpojo-$V.jar https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar \
     && gh attestation verify /tmp/openpojo-$V.jar -R OpenPojo/openpojo \
       --signer-workflow OpenPojo/openpojo/.github/workflows/release.yml --source-ref "refs/tags/openpojo-$V"
   ```

3. **The GitHub release** has the three jars and is marked Latest, until you give Latest back after a release
   candidate or a patch to an older minor (below):

   ```bash
   gh release view openpojo-$V && gh release list --limit 3
   ```

4. **The site** lists the minor, with `stable` among its aliases when it is the newest:

   ```bash
   curl -s https://openpojo.com/versions.json
   ```

   [openpojo.com](https://openpojo.com) opens that version, its version menu lists it, and no "unreleased" banner shows.

5. **javadoc.io** has the version's Javadoc. It builds a version's pages when asked, and had not built 1.0.0 twenty
   minutes after Central had the jar:

   ```bash
   curl -sI https://javadoc.io/static/com.openpojo/openpojo/$V/index.html | head -1
   ```

   On a 404, open its [versions page](https://javadoc.io/versions/com.openpojo/openpojo), press "Sync from Maven",
   tick the version and press "Upload 1 version". The pages are there within about ten minutes, and
   `https://javadoc.io/doc/com.openpojo/openpojo/$V` opens them.

## 4. After the release

In a pull request on master, once Central has the jar. `N` is the next minor's snapshot, X.(Y+1).0-SNAPSHOT for
X.Y.Z, so after a patch it is what master's pom already says:

```bash
./mvnw -q org.codehaus.mojo:versions-maven-plugin:2.26.0:set-property -Dproperty=api.baseline.version \
  -DnewVersion=$V -DgenerateBackupPoms=false
N=$(echo $V | awk -F. '{print $1 "." $2 + 1 ".0-SNAPSHOT"}')
./mvnw -q org.codehaus.mojo:versions-maven-plugin:2.26.0:set -DnewVersion=$N -DgenerateBackupPoms=false
./mvnw verify -Papi-check
```

- `api.baseline.version` moves to the release, so japicmp compares the next changes with it. Remove the `<exclude>`s
  in the `api-check` profile for breaks the release shipped; keep `*.internal.*`.
- After a minor, the pom moves to the next minor's snapshot: 1.1.0-SNAPSHOT after 1.0.0. After a patch it already is.
  Its `project.build.outputTimestamp` moves with the version, to the time of the command.
- The CHANGELOG gets an empty `## Unreleased (1.1.0)` above the dated section.
- `verify -Papi-check` passes, and its log has `Downloaded from central:` with `openpojo-$V.jar`, which shows japicmp
  found the release on Central. Without that line it compared with a copy in the local Maven repository, which may be
  one a rehearsal installed and not the release: run it again with `-Dmaven.repo.local=` set to an empty folder.

## Patch, minor and release candidate

- **A minor**, 1.1.0: every step above.
- **A patch from master**, 1.0.1 while master builds 1.1.0, when its Unreleased section has nothing under Behaviour
  changes, Added, Deprecated or Removed, and no fix that makes a rule or tester stricter: every step above. The
  Unreleased section is dated as 1.0.1 and the pom stays; the new `## Unreleased (1.1.0)` opens only after the
  release, in section 4's pull request, because the workflow's check reads the CHANGELOG's top heading. For the same
  reason a dry run of the patch passes only once the section is dated. The site replaces openpojo.com/1.0/.
- **A patch to an older minor**, 1.0.1 after 1.1.0. Name the branch, its newest release so far and the newest final
  release overall; the commands below use them with `V`, the patch you are releasing:

  ```bash
  B=release-1.0 Z=1.0.0 L=1.1.0
  ```

  The first time, make the branch from its minor's last tag:

  ```bash
  git push origin "openpojo-${Z:?}^{commit}:refs/heads/${B:?}"
  ```

  In a pull request into the branch, once at the start and again after each patch, with `Z` set to that patch, move
  its baseline to `Z`, its pom to the next patch's snapshot (1.0.1-SNAPSHOT after 1.0.0) and open
  `## Unreleased (1.0.1)` in its CHANGELOG. Drop the `<exclude>`s for breaks `Z` shipped, so CI holds each patch to
  1.0's API, not 0.9.1's. Section 4's commands are for master: its `N` is the next minor.

  ```bash
  ./mvnw -q org.codehaus.mojo:versions-maven-plugin:2.26.0:set-property -Dproperty=api.baseline.version \
    -DnewVersion=${Z:?} -DgenerateBackupPoms=false
  ./mvnw -q org.codehaus.mojo:versions-maven-plugin:2.26.0:set -DgenerateBackupPoms=false \
    -DnewVersion=$(echo $Z | awk -F. '{print $1 "." $2 "." $3 + 1 "-SNAPSHOT"}')
  ```

  No ruleset covers `release-*` branches, so nothing but you keeps pushes off them or waits for green checks. Fix it
  through pull requests into the branch, which CI runs. What a patch from master may not hold stays out of it too:
  anything for Behaviour changes, Added, Deprecated or Removed, and a fix that makes a rule or tester stricter. Date its
  CHANGELOG there and move the install snippets in `docs/pages` on (step 1.1's `git grep`): its site is built from the
  tag. The tag's run uses the branch's own copy of the workflow and of its check, and that check passes only a commit
  on master whose CI ran for a push. So in the first pull request into the branch, widen
  `.github/scripts/release-check.sh` there to the branch and its CI run started by hand: the three places are its
  `refs/remotes/origin/master`, its `--branch master` and its `--event push`, and `test_release_check.py` holds the
  same three. Until then the tag's run stops at its first job, and the tag has cost the patch its version number.
  There is no dry run that signs: a run started by hand from the branch runs the first job, and the environment
  starts the signing job only from master or a tag. CI runs on pushes to master only, so run CI on the branch's tip
  and tag the commit that run checked once it is green. Docs has no manual run, so check that it passed on the last
  pull request merged into the branch (`gh pr checks` with its number). Note the tip first, so an older run can't
  stand in for it:

  ```bash
  T= && git fetch origin && T=$(git rev-parse --verify -q "origin/${B:?}") && gh workflow run ci.yml --ref "$B"
  ```

  Once the run shows on the Actions tab, wait for it. When it is green, rehearse the branch's check with the
  CHANGELOG already dated: start a Release run by hand from the branch and see its first job, "Check and test", pass
  on the tip. The run then ends failed at the signing job, which the environment does not start from a branch:

  ```bash
  gh workflow run release.yml --ref "${B:?}" -f version=${V:?}
  ```

  Then tag; it stops unless the CHANGELOG's top heading at the tip dates `V`, which the tag's run asks for too, and
  the CI run passed:

  ```bash
  RUN=$(gh run list --workflow ci.yml --event workflow_dispatch --commit "${T:?}" --limit 1 \
    --json databaseId -q '.[0].databaseId')
  if git show "${T:?}:CHANGELOG.md" | grep -m 1 '^## ' | grep -F "## ${V:?} (" \
    | grep -qxE '## [^ ]+ \([0-9]{4}-[0-9]{2}-[0-9]{2}\)'; then
    gh run watch "${RUN:?no CI run for the tip yet}" --exit-status \
      && git tag -a "openpojo-$V" -m "OpenPojo $V" "$T" && git push origin "openpojo-$V"
  else
    echo "Not tagging: the CHANGELOG at $T does not date $V"
  fi
  ```

  The site replaces only openpojo.com/1.0/ and `stable` stays. The new GitHub release is marked Latest, so give that
  back. GitHub may start its notes at the newest tag, which the branch doesn't hold, so make them again from `Z`,
  before you move `Z` on; the notes change only when the new ones could be made. Copy the release's CHANGELOG
  section to master's, below its `## Unreleased` section, which stays the top heading; the baseline on master stays.

  ```bash
  gh release edit "openpojo-${L:?}" --latest
  NOTES=$(gh api repos/OpenPojo/openpojo/releases/generate-notes -f tag_name="openpojo-${V:?}" \
    -f previous_tag_name="openpojo-${Z:?}" -q .body) && [ -n "$NOTES" ] \
    && gh release edit "openpojo-$V" --notes "$NOTES"
  ```

- **A release candidate**, `V=1.1.0-RC1`: steps 1.2, 1.3, 2, 3.1 and 3.2, without dating the CHANGELOG. Central
  keeps it for good, no site is published, and the CHANGELOG, pom and baseline stay. Mark its GitHub release a
  pre-release and give Latest back to `L`, the newest final release:

  ```bash
  L=1.0.0
  gh release edit "openpojo-${V:?}" --prerelease && gh release edit "openpojo-${L:?}" --latest
  ```

  The final release's notes may then start at the candidate. After its run, check them; if they do, make them again
  from the last final release, as for a patch to an older minor, with `Z` set to that release.

## When a run fails

First look in the [Central Portal](https://central.sonatype.com/publishing/deployments) for the version. Central has
it when its deployment is publishing or published. While it is pending, validating or validated, wait until it
moves on. A failed one never reached Central: drop it there, then go on as for nothing reaching Central.

- **The check refused the commit** (the first job stopped at "Check the commit", before anything was built): its
  error says which test. When CI had not passed, look for CI's run of that commit's push to master
  (`gh run list --workflow ci.yml --branch master --event push --commit <sha>`): wait for it, or re-run it if it
  failed or was cancelled, then press Re-run failed jobs. If it lists nothing, the commit never was master's head,
  as a pull request's own commit under its merge commit, and no run will come. A dry run refused for another reason
  is started again, from master or with the version the CHANGELOG names. A tag whose commit is not on master or
  never was its head, or whose CHANGELOG does not date the version, can never pass: release the next patch, as
  below for a fix that needs a change.
- **Nothing reached Central** (a failed build or test, signing, a 429 from Maven Central): press Re-run failed jobs on
  the run's page and, when it is the signing job that runs again, approve it again. When the fix needs a change,
  merge it and release the next patch: the tag stays where it is. In the fix's pull request, date the CHANGELOG
  section as the next patch, with a line saying the version before it was tagged but never published, and move the
  install snippets on (step 1's `git grep`). Section 4 waits for the version that reaches Central. After that
  patch's run, check its release notes: if they start at the unpublished tag, make them again from the last
  published version, as for a patch to an older minor, with `Z` set to that version.
- **Central has it, a later step failed**: don't re-run the job; Central refuses a version it already has. Once step
  3's Central check finds the jar, make the GitHub release from the jars on Central, the published files, not the dry
  run's. Then, for a final release, publish the site by hand, as below: its job runs only after the publishing job
  succeeds; a release candidate has no site. It creates the release only once all three jars downloaded:

  ```bash
  D=/tmp/openpojo-$V-release && rm -rf $D && mkdir -p $D && ALL=yes
  for f in openpojo-$V.jar openpojo-$V-sources.jar openpojo-$V-javadoc.jar; do
    curl -sf -o $D/$f https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/$f \
      || { ALL=; echo "Central has no $f yet"; }
  done
  [ -n "$ALL" ] && gh release create "openpojo-${V:?}" -R OpenPojo/openpojo --verify-tag --generate-notes \
    --title "OpenPojo $V" $D/*.jar
  ```

  A published release already has its three jars: `gh release create` publishes only once they are uploaded. If a
  failed run left a draft, delete the draft on the releases page and run the block above. Never delete a published
  release: releases here are immutable, and GitHub never accepts another one for the same tag.

  Only the run can attest the jars. If its attestation step failed, step 3.2 fails too; say so in the notes:

  ```bash
  NOTES=$(gh release view "openpojo-${V:?}" -R OpenPojo/openpojo --json body -q .body) \
    && printf '%s\n\n%s\n' "$NOTES" "These jars have no build attestation: the run's attestation step failed." \
    | gh release edit "openpojo-$V" -R OpenPojo/openpojo --notes-file -
  ```

- **Publish the site failed**: press Re-run failed jobs. The publishing job doesn't run again, so nothing goes to
  Central twice.
- **The site by hand**, as the job does it, with JDK 9 or later, Python 3.11 or later and `jq`, for a final release
  only: like the job, it stops for a version with a suffix. It builds from a worktree of the tag and stops at the
  first error, so nothing is published if the tag is missing or the site's versions can't be listed. `stable` moves
  only to the newest minor, as in the job, and the settings stay in the subshell:

  ```bash
  M=$(echo "${V:?}" | sed -nE 's/^([0-9]+\.[0-9]+)\.[0-9]+$/\1/p')
  [ -n "$M" ] || echo "No site for $V: only a final release, X.Y.Z, gets one"
  [ -n "$M" ] && rm -rf /tmp/openpojo-site /tmp/openpojo-docs /tmp/openpojo-pages && git worktree prune \
    && git fetch origin && git worktree add /tmp/openpojo-site "openpojo-$V" && (
    set -e -o pipefail
    cd /tmp/openpojo-site
    python3 -m venv /tmp/openpojo-docs
    /tmp/openpojo-docs/bin/pip install -q --require-hashes -r docs/requirements.txt
    ./mvnw -q -Pdocs javadoc:javadoc
    export PATH=/tmp/openpojo-docs/bin:$PATH DOCS_RELEASED=true DOCS_BUILD=$(git rev-parse HEAD)
    git fetch --no-tags origin +gh-pages:gh-pages
    VERSIONS=$(mike list --json | jq -r '.[].version')
    NEWEST=$( { echo "$VERSIONS"; echo $M; } | grep -E '^[0-9]+\.[0-9]+$' | sort -V | tail -n 1)
    if [ "$NEWEST" = "$M" ]; then
      mike deploy --push --update-aliases --alias-type redirect --title $M $M stable
      mike set-default --push stable
    else
      mike deploy --push --title $M $M
    fi
  )
  [ -d /tmp/openpojo-site ] && git worktree remove --force /tmp/openpojo-site
  ```

## Once, at 1.0.0

After the release, in this order:

1. **Once the site is live**, remove the 2018 site from `gh-pages`. Keep `CNAME`, and `index.html`, now mike's redirect
   to `stable`. It stops at the first error, so nothing is committed outside the worktree:

   ```bash
   rm -rf /tmp/openpojo-pages && git worktree prune && git fetch origin +gh-pages:gh-pages \
     && git worktree add /tmp/openpojo-pages gh-pages && (
     set -e
     cd /tmp/openpojo-pages
     git rm -r -q index-future.html images javascripts stylesheets params.json
     git commit -m "#240 Remove the 2018 site, which the documentation site replaces"
     git push origin gh-pages
   )
   [ -d /tmp/openpojo-pages ] && git worktree remove /tmp/openpojo-pages
   ```

   openpojo.com still opens 1.0, and <https://openpojo.com/params.json> is a 404.
2. **The README**, in a pull request of its own (#478), not in the CHANGELOG's before the tag: shorten it to the site's
   summary, with 1.0.0 in its install snippets and a link to openpojo.com. Keep its "Verifying a download" section: it
   names the signing key. Nothing may point at a section the short README drops:
   `git grep -n -i -E 'readme|openpojo#' -- . ':!README.md'` lists every mention.
3. **The wiki**: its Home points to openpojo.com, and each of the eight 2020 tutorials starts with "For OpenPojo 0.9.1
   and earlier; for 1.0 and later, see [openpojo.com](https://openpojo.com)". Edit it on
   [GitHub](https://github.com/OpenPojo/openpojo/wiki) or clone `https://github.com/OpenPojo/openpojo.wiki.git`.
4. **Add to this file** whatever the release showed it missed: the javadoc.io check of section 3 (#476) and the
   download line of section 4 (#479).
