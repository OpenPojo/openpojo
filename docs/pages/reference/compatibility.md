# Compatibility

What OpenPojo promises from 1.0.0 on, for every 1.x release:

- **What is API.** Every public type outside the packages named `internal`, with its public and protected members.
  That includes packages named `impl`, where the rules, the testers and `PojoClassFactory` live. A package named
  `internal`, or inside one, is not API and may change in any release.
- **Versions.** A patch release fixes defects. A minor release adds API and may deprecate it. Deprecated API is removed
  only in a major release.
- **Runs.** A run in which no rule was evaluated and no tester ran on any class fails: the package and its filters
  selected none, the list was empty, or the validator left out every class in it. A tester that runs and finds nothing
  to check in a class, such as `EqualsAndHashCodeTester` on a class that keeps identity `equals`, does not fail the run.
  `validate(package, ..)` and `validateRecursively` also fail when a class of the package cannot be loaded;
  `PojoClassFactory.getPojoClasses` returns the classes that load and warns about the rest. What the validator leaves
  out of a run is logged as a warning, and listed in its failure when the run fails.
- **Messages.** Failure messages, log lines and `toString()` output, `BusinessIdentity.toString` included, are written
  for people. They may change in any release.
- **Checks.** A minor release may add a check or make a rule or tester stricter, so a class that passed may fail after
  an upgrade. A patch release does neither.
- **Seeds.** A seed repeats a validator's random values on the same OpenPojo version and the same JDK. Another
  OpenPojo version, a patch release included, or another JDK may draw other values.
  [What a seed does not repeat](../how-it-works/random-values.md#what-a-seed-does-not-repeat) lists what else it
  does not repeat.
