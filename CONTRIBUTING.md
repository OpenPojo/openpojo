# Contributing to OpenPojo

Thanks for helping. Open an issue first for anything larger than a small fix, so we can agree on the approach before
you write it.

## Building

Any JDK from 8 on builds OpenPojo, and the Maven wrapper fetches Maven itself:

```
./mvnw verify
```

That compiles, runs the test suite, builds the jar and runs PMD and its copy-paste detector, CPD, which fail the build
on any finding in `src/main/java` and name each one in the log. The tests for records and sealed types, in
`src/test/java17`, compile and run only on JDK 17 or later. The build compiles for Java 8: with the JDK that runs
Maven, or with JDK 21 when your `~/.m2/toolchains.xml` lists one, as CI's does. On a JDK newer than 21, list one, so
the build doesn't depend on that JDK still compiling for Java 8. More checks you can run locally:

- `./mvnw verify -Papi-check` fails on a change to the public API that breaks code compiled or written against the last
  release, as it does on every pull request. A new class passes, and so does a new method, except an abstract one on a
  public interface or abstract class: give it a default instead, as `Rule` and `Tester` do. A break made on purpose
  waits for a major release, and needs an `<exclude>` in the `api-check` profile of `pom.xml` and an entry under
  "Removed" in the CHANGELOG; see [Changing the public API](#changing-the-public-api). Packages named `internal`, or
  inside one, are left out; see [Compatibility](docs/pages/reference/compatibility.md).
- `scripts/pit.sh changed` runs PIT mutation testing on the classes your branch changes, opens its report and fails
  when the lines you changed score under 98%, as the Mutation testing check on a pull request does (see below). It needs
  `python3`, and JDK 21 for the same numbers as the check.
- `./mvnw verify -Dsurefire.moduleArgs=` on JDK 17 or later runs the tests without the `--add-opens` flags, and
  `./mvnw verify -Dsurefire.extraArgs=--illegal-final-field-mutation=deny` on JDK 26 or later denies reflective
  final-field writes, as two kinds of CI leg do (see below).

## Changing the public API

From 1.0.0 on, API that a release has shipped is removed in two steps. First deprecate it, in a minor or major release,
never in a patch: add `@Deprecated`, a Javadoc `@deprecated` note that names what to use instead (or says nothing
replaces it yet and what is planned) and the major release that removes it, and an entry under "Deprecated" in the
CHANGELOG. It keeps working as before until then. Then remove it in that major release and not earlier, with an
`<exclude>` in the `api-check` profile, an entry under "Removed" in the CHANGELOG and a step in the upgrade guide. API
that no release has shipped can be changed or removed directly.

What users are promised between releases is in [Compatibility](docs/pages/reference/compatibility.md).

## Documentation

The site at [openpojo.com](https://openpojo.com) is built from `docs/pages` by [Zensical](https://zensical.org), with
one copy per minor version, made by [mike](https://github.com/squidfunk/mike). A change that alters what a page says
changes the page in the same pull request.

To see it locally, with Python 3.11 or later, install the tools outside the repository and serve the site on
<http://localhost:8000>:

```
python3 -m venv ~/.venvs/openpojo-docs
~/.venvs/openpojo-docs/bin/pip install --require-hashes -r docs/requirements.txt
~/.venvs/openpojo-docs/bin/zensical serve
```

`zensical build --strict` fails on a broken link or a missing sample. Its API reference is Javadoc, which
`./mvnw -Pdocs javadoc:javadoc` writes to `docs/pages/apidocs`. Run it once before serving, on JDK 9 or later, or the
links to the Javadoc lead nowhere: the build doesn't check them.

The Docs workflow builds the site with `--strict` on every pull request. The Release workflow publishes it once a
release succeeds: the tag `openpojo-1.0.1` updates openpojo.com/1.0/, and the newest minor is what openpojo.com
opens. Every page links to its Markdown on GitHub, so a reader who spots a mistake can propose the fix.

The site has a tutorial (`tutorial/`), how it works (`how-it-works/`), guides (`guides/`), a troubleshooting page and
a reference (`reference/`). Readers come with a task or a failing test, not to read:

- Code first, a diagram where it helps, few words. Put detail in a collapsed `??? info "Go deeper: …"` block.
- Draw diagrams in Mermaid. `DocsPagesTest` fails when a diagram names a class that is not in `src/main/java`, when a
  heading of `troubleshooting.md` quotes a message that is no longer there (`…` stands for any text), and when
  `reference/rules-and-testers.md` leaves out a public rule, tester or filter.
- In a drawing a page holds as `<svg>`, write a link's address as `xlink:href`, not `href`. The theme sets `href` on
  every element of a page it loads, an SVG element's cannot be set, and the page is then never shown when a reader
  follows a link to it. `DocsPagesTest` fails on a plain `href` there. The fault is Zensical 0.1.7's
  ([zensical#1276](https://github.com/zensical/zensical/issues/1276)): once a release fixes it, `href` is right again
  and the test can go.
- Don't type Java into a page. Put it in a test in `src/test/java/com/example`, or `src/test/java17/com/example` for
  records and sealed types, between `// --8<-- [start:name]` and `// --8<-- [end:name]`, and include it with
  `--8<-- "File.java:name"`. That way CI compiles and runs every sample. `DocsPagesTest` also fails when an include
  names a file or section that is gone, and when a section is shown on no page.
- To move to newer tools, change the versions in `docs/requirements.in` and run the command at the top of
  `docs/requirements.txt`.

## Pull requests

- Branch from `master`, and start each commit message with the issue number, as in `#114 ...`.
- Write the test first. Tests use JUnit 4; check an expected exception with `try`, `Assert.fail` and `catch`.
- Keep to the Java 8 language and library: CI runs the suite on JDK 8, and the build fails when any dependency, test
  ones included, needs a newer JDK. A test that needs a newer JDK at run time skips itself below it with `Assume`; one
  that needs newer language, such as records or sealed types, goes in `src/test/java17`.
- Fix what PMD finds. Where a finding is wrong, suppress that one occurrence with `@SuppressWarnings("PMD.<Rule>")` and
  a comment saying why, rather than turning the rule off, so it keeps catching the rest.
- Test the code you add or change so that PIT scores those lines at 98% or more in each of its three numbers: line
  coverage (a test runs the line), mutation coverage (a test fails for each change PIT makes to the line) and test
  strength (the same, counting only the changes a test reaches). There is no allowance for a small change: under 50
  mutants, one that no test kills fails it. The Mutation testing check's log names each surviving mutant and each line
  no test runs, and the code report comment lists them. Only the lines you change count, not the rest of their class,
  except that a statement of several lines counts whole: PIT cannot tell which of its lines a mutant is on.
- Where no test can check a class or method, say because it runs only on JDK 8 and the check runs on JDK 21, add it to
  [.github/pit-exceptions.txt](.github/pit-exceptions.txt) with the reason, which is reviewed like the code.
- Move code CPD finds duplicated into one place. Where a duplicate is meant to stay, put `// CPD-OFF` and a comment
  saying why before one copy, and `// CPD-ON` after it. Leave the other copy unmarked, so CPD still reports a third.
  CPD reports code repeated for 100 tokens or more, about 10 to 30 lines.
- Put a class that is public only so that OpenPojo's own packages can share it in an `internal` package of its
  component. Validation (`validation`), identity (`business`) and the core they share (the other packages) don't use
  each other's `internal` packages: `InternalPackagesTest` fails on a use its friend list doesn't name.
- Keep lines to 120 characters. A new Java file starts with the license header the other files carry.
- In a workflow, reference an action by its full commit SHA with the version in a trailing comment, as in
  `actions/checkout@<sha> # v7.0.1`. Nothing bumps these for you: Dependabot opens security updates only, and it raises
  no alert for an action pinned by SHA.
- Note a change users will notice in [CHANGELOG.md](CHANGELOG.md), under "Unreleased".

Every pull request runs on JDK 8, 11, 17, 21, 25 and 27, plus JDK 27 with reflective final-field writes denied, and JDK
17 and 27 without the `--add-opens` flags the build gives its own tests on JDK 9 and later, and JDK 21 on Windows, where
`NetworkShareTest` reads classes and jars from a network share. So a test passing locally can still fail there: a test
that compares paths, for one, has to allow for Windows' drive letters and backslashes. A test that needs a JDK package
opened checks the test helper `JdkEncapsulation.isOpen(..)` (in `src/test/java/com/openpojo/utils/jdk`) and, where the
package is closed, asserts that the failure names the flag with `JdkEncapsulation.assertRefusedNaming(..)`. A test that
writes a final field through reflection also passes when the JDK denies the write, as `PojoFieldImplAccessibilityTest`
does. A comment on the pull request then shows the coverage of the lines you changed. A PMD or CPD finding fails the
build instead, and that leg's log names it.

Each night `master` changed, or its last run failed, PIT runs on every class. That run fails when one of the three
numbers is under its floor in `.github/workflows/mutation.yml`. The floors only go up: when tests improve the numbers,
the run's summary says what each floor can be raised to.

## Releasing

[RELEASING.md](RELEASING.md) lists, in order, the steps to cut a release and publish it and its documentation site.
