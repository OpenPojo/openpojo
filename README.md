# OpenPojo [![CI](https://github.com/OpenPojo/openpojo/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/OpenPojo/openpojo/actions/workflows/ci.yml) [![Coverage Status](https://coveralls.io/repos/github/OpenPojo/openpojo/badge.svg?branch=master)](https://coveralls.io/github/OpenPojo/openpojo?branch=master) [![Mutation score](https://img.shields.io/endpoint?style=flat&url=https%3A%2F%2Fbadge-api.stryker-mutator.io%2Fgithub.com%2FOpenPojo%2Fopenpojo%2Fmaster)](https://dashboard.stryker-mutator.io/reports/github.com/OpenPojo/openpojo/master) [![Maven Central](https://img.shields.io/maven-central/v/com.openpojo/openpojo)](https://central.sonatype.com/artifact/com.openpojo/openpojo)
POJO Testing &amp; Identity Management Made Trivial

## Getting OpenPojo

The latest release is [0.9.1](https://github.com/OpenPojo/openpojo/releases/tag/openpojo-0.9.1). `master` is working
towards 1.0.0; see the [CHANGELOG](CHANGELOG.md) for what changes and how to upgrade.

Maven:
```xml
<dependency>
  <groupId>com.openpojo</groupId>
  <artifactId>openpojo</artifactId>
  <version>0.9.1</version>
  <scope>test</scope>
</dependency>
```

Gradle:
```groovy
testImplementation 'com.openpojo:openpojo:0.9.1'
```

OpenPojo needs no other library. On a Java runtime cut down to `java.base`, it also needs the `java.logging` module,
or SLF4J or Log4j 2. Add the libraries below to your test classpath when you need them:

| You want | Add |
|---|---|
| Abstract classes validated through a generated subclass | `org.ow2.asm:asm` 9.x (9.0 or later; tested with 9.11.1). Without it, testers on an abstract class fail; leave abstract classes out with `FilterNonConcrete` if you don't want them tested |
| `ValidatorBuilder.withAccessorsCheckedByBytecode()` | `org.ow2.asm:asm` 9.x, new enough for the Java release your classes are compiled for: see the table below. Without it, building the validator fails |
| OpenPojo's log output in your logging setup | SLF4J 2.x, or Log4j 2 (`log4j-api`); otherwise it logs through `java.util.logging` |
| Failures reported through your test framework's asserts | TestNG or JUnit 4, found in that order; otherwise a plain `AssertionError` |

The subclass of an abstract class is generated without reading its class file, so any ASM 9 will do for it.
`withAccessorsCheckedByBytecode()` reads the class files of the classes whose accessors it checks, and ASM reads class
files up to the Java release it was made for. An older ASM 9, which often arrives through another dependency, cannot
open a newer class, and that validation fails with
`Cannot open [...] with ASM [...]: ... Unsupported class file major version ...`. Use at least the ASM for the Java
release your classes are compiled for; the JDK's own class files are not read.

| Class files of | Java 16 and older | 17 | 18 | 19 | 20 | 21 | 22 | 23 | 24 | 25 | 26 | 27 | 28 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| ASM | 9.0 | 9.1 | 9.2 | 9.3 | 9.4 | 9.5 | 9.6 | 9.7 | 9.7.1 | 9.8 | 9.9 | 9.10 | 9.11 |

## Verifying a download

Every jar and POM OpenPojo publishes to Maven Central has a PGP signature beside it: the same name with `.asc`
added. Releases from 1.0.0 on are signed with this key:

```text
pub   rsa4096 2026-12-07
      7B09 0EEC 4DE8 5535 638A  14CF 4990 9E3C 45BD CE8D
uid   Osman Shoukry <oshoukry@openpojo.com>
```

0.8.11 to 0.9.1 were signed with another key, `23D1 81EA 25F5 0820 10AC  D475 874E 8DCF CBE9 B32B`.

To check a jar, fetch the key by its fingerprint and verify the signature:

```bash
V=1.0.0
curl -fsSO https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar
curl -fsSO https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar.asc
gpg --keyserver hkps://keyserver.ubuntu.com --recv-keys 7B090EEC4DE85535638A14CF49909E3C45BDCE8D
gpg --verify openpojo-$V.jar.asc openpojo-$V.jar
```

`gpg` answers `Good signature from "Osman Shoukry <oshoukry@openpojo.com>"` and prints the fingerprint above. It also
warns that the key is not certified with a trusted signature: that only says you have not signed the key yourself.

## Supported JDKs

OpenPojo is compiled for Java 8 and tested on every pull request on JDK 8, 11, 17, 21, 25 and 27, plus JDK 27 with
reflective final-field writes denied, JDK 17 and 27 without any `--add-opens` flag, the way your own tests run by
default, and JDK 21 on Windows. A weekly job runs the suite on the next early-access JDK.

Records are recognised on JDK 16+ (`PojoClass.isRecord()`) and sealed types on JDK 17+ (`isSealed()`). A record's
accessors count as its getters, and its components are only ever set through the canonical constructor. A sealed
interface or abstract class is made from one of its permitted subclasses, chosen at random.

## Testing Example
```java
public class PojoTest {
  // Configured for expectation, so we know when a class gets added or removed.
  private static final int EXPECTED_CLASS_COUNT = 1;

  // The package to test
  private static final String POJO_PACKAGE = "com.openpojo.sample";

  @Test
  public void ensureExpectedPojoCount() {
    List <PojoClass> pojoClasses = PojoClassFactory.getPojoClasses(POJO_PACKAGE,
                                                                   new FilterPackageInfo());
    Assert.assertEquals("Classes added / removed?", EXPECTED_CLASS_COUNT, pojoClasses.size());
  }

  @Test
  public void testPojoStructureAndBehavior() {
    Validator validator = ValidatorBuilder.create()
                            // Add Rules to validate structure for POJO_PACKAGE
                            // See com.openpojo.validation.rule.impl for more ...
                            .with(new GetterMustExistRule())
                            .with(new SetterMustExistRule())
                            // Add Testers to validate behaviour for POJO_PACKAGE
                            // See com.openpojo.validation.test.impl for more ...
                            .with(new SetterTester())
                            .with(new GetterTester())
                            .build();

    validator.validate(POJO_PACKAGE, new FilterPackageInfo());
  }
}
```

## Testing equals and hashCode

`EqualsAndHashCodeTester` tests the `equals` and `hashCode` a class already has, whether hand-written,
IDE-generated, from Lombok or a record's, with no per-class setup:

```java
ValidatorBuilder.create()
    .with(new EqualsAndHashCodeTester())
    .build()
    .validate(POJO_PACKAGE, new FilterPackageInfo());
```

- **What it checks:** an instance equals itself and not `null` or another type; two instances built from equal,
  but separate, constructor arguments and field values are equal both ways and share a hash code, which catches a
  field compared with `==` on `String`, `Integer`, `Long`, `Double`, `BigDecimal`, `java.util.Date`, `List`, `Set` and
  `Map`, among others, and not on types such as `LocalDate` or `UUID`; an unchanged instance keeps its hash code; an
  instance that differs in one field,
  inherited fields included, is equal to the original both ways or neither; and a field `equals` ignores does not
  change the hash code.
- **Immutable classes:** to vary a final field it changes the constructor argument the field is assigned from, even
  when the field is a parent's assigned through `super(...)`, so it never writes a final field and needs no JVM flag
  on any JDK.
- **What it reports:** it logs, per class, which fields take part in `equals` and which it ignores, and warns about a
  field it could not vary, such as a final field computed in the constructor.
- **Strict mode:** `new EqualsAndHashCodeTester().strict()` also fails on those.
- **Fields to leave alone:** name them when you construct it, as in `new EqualsAndHashCodeTester("cachedHash")`. A
  named field is never filled or varied: every instance gets what it holds when the first one is built. So a cached
  hash code is computed for real, a record component `equals` compares by reference, such as an array, gets the same
  argument in equal instances, and a `@BusinessKey` field gets the same key. Strict mode does not fail on it.
- **With `@BusinessKey`:** on a class whose `equals` and `hashCode` dispatch to `BusinessIdentity`, the real
  `BusinessIdentity` runs, so the report shows the key fields as the ones in `equals`. `BusinessIdentityTester`
  still checks the dispatch itself.
- **Skipped:** a class that keeps identity equality, or declares `equals` or `hashCode` abstract for its subclasses
  to write, is skipped.

## When validation fails

The validator runs every rule and tester on every class, then fails once with everything it found:

```
3 violations in 2 classes; 1 skipped:
com.example.Person
  - [PojoFieldImpl [field=private java.lang.String com.example.Person.name, ...]] is missing a getter
  - Getter returned non equal value for field=[...] (random values from ValidatorBuilder.withSeed(42L))
com.example.Address
  - java.lang.IllegalStateException: street must not be blank

Skipped:
  - com.example.Status: testers do not run on an interface or an enum.

Random values from ValidatorBuilder.withSeed(42L).
```

An exception thrown while validating is attached to the error as a suppressed exception, with its stack trace. A run
with one violation fails with that violation itself, of the type it had before 1.0.0, with anything skipped attached
as a suppressed note. What was skipped is also logged at WARN, on a passing run too.

To stop at the first violation instead, as OpenPojo did before 1.0.0, build the validator with
`ValidatorBuilder.create().with(...).stopAtFirstViolation().build()`.

A rule reports every offending field by overriding `evaluate(PojoClass, Violations)`, and implements
`evaluate(PojoClass)` with `Violations.evaluate(this, pojoClass)` so that a direct call reports them all too:

```java
public class NoStringFieldsRule implements Rule {
  public void evaluate(PojoClass pojoClass) {
    Violations.evaluate(this, pojoClass);
  }

  public void evaluate(PojoClass pojoClass, Violations violations) {
    for (PojoField field : pojoClass.getPojoFields())
      if (field.getType() == String.class)
        violations.add("[" + field + "] is a String");
  }
}
```

A tester does the same with `run(PojoClass, Violations)` and `Violations.run(this, pojoClass)`. A rule or tester that
implements only `evaluate(PojoClass)` or `run(PojoClass)` works as it did, and reports its first violation.

## Identity Management Example
```java
public class Person {
  @BusinessKey(caseSensitive = false)  //Configure your field(s)
  private String lastName;

  @Override
  public boolean equals(Object obj) {
    return BusinessIdentity.areEqual(this, obj);
  }

  @Override
  public int hashCode() {
    return BusinessIdentity.getHashCode(this);
  }

  @Override
  public String toString() {
      return BusinessIdentity.toString(this);
  }
}
```

## Repeating random values

The testers fill fields with random values. Each validator draws them from one seed: the one you give
`ValidatorBuilder.withSeed`, or one its builder makes. A failure names the seed, whichever it is:

```
Getter returned non equal value for field=[...] (random values from ValidatorBuilder.withSeed(4152776493L))
```

The failure messages of the testers that use random values end with it, the report of a run ends with it, and any
other failure while testers run carries it as a suppressed exception.

Build the validator with that seed, and its testers draw the same values again on the same OpenPojo version and the
same JDK, on any thread and whichever tests ran before:

```java
Validator validator = ValidatorBuilder.create()
    .with(new GetterTester(), new SetterTester())
    .withSeed(4152776493L)
    .build();
```

The validator restarts the random source before each tester, from its seed and the name of the class it tests, so the
values of a class do not depend on which classes it validated before. Validating a class again with the same validator
therefore repeats its values, and so does another validator built by the same builder; to try other values, start from
a new `ValidatorBuilder.create()`, or give `withSeed` a few values of your own. There is no seed for the whole JVM.

A validator also logs its seed at DEBUG each time it starts, under the logger `com.openpojo.validation.Validator`, for
a run that hangs or ends the JVM before it can fail.

OpenPojo's testers called directly, such as `new GetterTester().run(pojoClass)`, draw from a seed of the thread that
calls them, restart from it and the name of the class in the same way, and name it in their own failure messages:
`ValidatorBuilder.create().with(new GetterTester()).withSeed(seed).build().validate(pojoClass)` repeats the values. A
failure they do not report themselves, such as an exception the class under test throws, carries the seed only when a
validator runs the tester. A tester of your own that you call directly calls
`RandomSource.reseed(pojoClass.getClazz())` first to do the same.

A `RandomGenerator` you register should draw from `RandomSource.getRandom()` for the seed to repeat its values too.

The seed does not repeat:

- Values you draw yourself with `RandomFactory` outside a validator. Each thread draws them from a source of its own,
  so two threads do not draw the same values, and no seed repeats them.
- Values drawn on another thread than the one that runs the validator, such as those of a tester, a generator or a
  class under test that hands its work to a thread pool.
- Values a rule of your own draws. The source is restarted before each tester, not before the rules, and a rule's
  failure does not name the seed.
- The `toString()` and `hashCode()` of a generated `Object` or of a generated subclass of an abstract class, which are
  the JVM's identity hash codes.
- Values after you change the registered generators, the class, or the OpenPojo version.
- On another JDK version: a random `ZoneId`, `TimeZone`, `ZonedDateTime` or `Clock`, whose zone is picked from the
  JDK's list of zones; the `java.time` values made from a random `ZonedDateTime` other than `Instant`, such as
  `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `OffsetTime` and `MonthDay`; and a random `Currency`,
  picked from the JDK's list of currencies.
- A random `Charset` on a Java runtime with other charsets: it is picked from those the runtime has.
- A `GregorianCalendar`: OpenPojo has no generator for it and calls its constructor, which reads the clock and the
  JVM's default time zone and locale.
- The time zone and locale of a random `Calendar`, and the offset of a random `XMLGregorianCalendar`: they are the
  JVM's defaults.

## Configuring one validator

`RandomFactory.addRandomGenerator` and `AttributeHelper.registerFieldPrefix` configure the whole JVM: every later test
sees them. `AttributeHelper.registerFieldPrefix` is deprecated and removed in 2.0; give field prefixes with
`withFieldPrefix` instead. To configure one validator only, give it its own generators, field, getter or setter
prefixes, seed or bytecode check of accessors when you build it:

```java
Validator validator = ValidatorBuilder.create()
    .with(new GetterMustExistRule(), new SetterMustExistRule())
    .with(new GetterTester(), new SetterTester())
    .withFieldPrefix("m")                       // mName is matched with getName() and setName(..)
    .withGetterPrefix("has")                    // hasExtensions() is the getter of extensions
    .withSetterPrefix("with")                   // withName(..) is the setter of name, fluent or a wither
    .withRandomGenerator(new MyMoneyGenerator()) // used for its types before the registered generators
    .withSeed(42)                               // this validator's values repeat, whatever ran before it
    .withAccessorsCheckedByBytecode()           // getSize() that never reads the field size is not its getter
    .build();
```

They apply while that validator runs, on the thread that runs it, and before the JVM-wide configuration, which they
leave as it was. A failure names the seed as `ValidatorBuilder.withSeed(42L)`. Two validators built differently run in
one JVM, in any order, without affecting each other. A validator run inside another, from a rule or a tester, uses the
seed and configuration of the one already running in place of its own, and logs a warning. For a `List<String>` or
`Map<String, Integer>` field, a generator of yours for `List` or `Map` is asked only when it implements
`ParameterizableRandomGenerator`.

- A validator with a field, getter or setter prefix, or the bytecode check, builds its own `PojoClass` for each class
  it validates, since accessors are found when a `PojoClass` is built. A `PojoClass` you pass it counts only for its
  class.
- Getter and setter prefixes are tried in the order you add them, before `get`/`is` and `set`, which are still tried, so
  `hasActive()` is the getter of `active` even when `isActive()` exists, and `isActive()` is then not tested. They apply
  to fields of any type, in the forms `get` and `set` take: Lombok's `withAField(..)` for `aField`, `withActive(..)` for
  `isActive`, and `withName(..)` for `mName` with the field prefix `m`. A getter must still return a type the field's
  value fits. A getter or setter found through a prefix must be static exactly when its field is, and a static
  `withName(..)` that returns an instance of its class is a factory, not a setter, even of a static field. An abstract
  one is passed over for the next name. A setter found through a prefix may return anything: `SetterTester` checks a
  fluent one, which returns the instance, as any setter, and a wither, such as one Lombok's `@With` makes, on the copy
  it returns. It is found on final fields too; `SetterMustExistRule` still asks no final field for a setter.
- A method named after a field, `name()` or `name(..)`, is its getter or setter when the class has no `getName()` or
  `setName(..)`, unless it is private or a JDK type the class extends declares it (`Iterator.next()`,
  `Collection.size()`, `hashCode()`). So `size()` next to a field `size` is taken as its getter, and `GetterTester`
  fails it if it returns something else, such as `items.size()`.
- `withAccessorsCheckedByBytecode()` reads each accessor's bytecode with ASM, `getSize()` and `size()` alike, and
  passes over a getter that never reads its field, or a setter that never writes it, for the next name tried. A
  wither, which makes an instance of its class, is still a setter.
- Values drawn on a thread your rule or tester starts use the JVM-wide configuration.
- `RandomFactory.addRandomGenerator` called during the run still registers for the whole JVM.

## Compatibility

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
  [Repeating random values](#repeating-random-values) lists what else a seed does not repeat.

## Internal packages

A package named `internal`, or inside one, such as `com.openpojo.reflection.internal.construct`, is not API. It holds
classes that OpenPojo's own packages share. Code outside OpenPojo must not use them: any release may change or remove
them, and the API check that guards every other public class leaves them out.

## Running on newer JDKs

Validating your own classes needs no JVM flags on any supported JDK, as long as OpenPojo can make a random value of
each of their field and constructor argument types. A type it cannot make needs a `RandomGenerator` of your own, or,
for some JDK types on JDK 16 and later, a flag; for a JDK-internal type only the flag works. These cases apply to the
`master` builds and the upcoming 1.0.0.

### Field types OpenPojo cannot make

A tester builds instances through a constructor with random arguments and fills each field with a random value.
OpenPojo has generators for the JDK types beans usually hold: primitives and their wrappers, `String`, `BigDecimal`,
`BigInteger`, `Date`, `Calendar`, the ISO dates, times and durations of `java.time`, collections and maps,
`Optional`, `UUID`, `URI`, `URL`, `File` (a relative path that need not exist), `Currency`, `Pattern`, `InetAddress`,
the `java.nio` buffers, `Charset`, `Clock`, `InputStream`, `OutputStream`, `Reader` and `Writer` (in memory), and
formats. It makes any other class through one of its constructors, with random arguments, an interface through a
proxy, an abstract class through a generated subclass, and a sealed type through one of its permitted subclasses.

A field or constructor argument of one of the following types fails the tester instead:

- **From JDK 16**, a concrete JDK class with no public constructor that OpenPojo has no generator for, such as
  `java.nio.file.attribute.FileTime`, `java.util.regex.Matcher`, `java.util.logging.Level` and `Logger`,
  `java.time.temporal.ValueRange`, `java.time.zone.ZoneRules`, the `JapaneseDate`, `MinguoDate` and
  `ThaiBuddhistDate` of `java.time.chrono`, `java.lang.Package`, `java.net.NetworkInterface` and
  `java.security.KeyStore`. The JDK does not let OpenPojo call their constructors. The failure names the type,
  `RandomFactory.addRandomGenerator(..)`, and the `--add-opens` flag that would let OpenPojo call them. Register a
  generator for the type, or pass the flag.
- **On any JDK**, a type whose constructor refuses the random arguments it gets: always, as for `ZipFile`, `JarFile`,
  `GZIPInputStream` and `RandomAccessFile`, which need a real file, stream or mode; or for some seeds, as for
  `CountDownLatch`, whose count must not be negative. The failure names the constructor and the exception that
  stopped it. Register a generator for the type; no flag helps.
- **From JDK 16**, a JDK-internal type, such as the Kerberos types in `sun.security.krb5`. OpenPojo's generators for
  them need their packages opened, `sun.security.krb5` and `sun.security.krb5.internal` of `java.security.jgss`, and
  a generator of your own could not reach them either. The failure names the flag for the package it needs.

A generator for `FileTime`, given to one validator:

```java
public class FileTimeRandomGenerator implements RandomGenerator {
  public Collection<Class<?>> getTypes() {
    return Collections.<Class<?>>singletonList(FileTime.class);
  }

  public Object doGenerate(Class<?> type) {
    return FileTime.fromMillis(RandomSource.getRandom().nextLong());
  }
}

ValidatorBuilder.create()
    .with(new GetterTester(), new SetterTester())
    .withRandomGenerator(new FileTimeRandomGenerator())
    .build()
    .validate(pojoClass);
```

`RandomFactory.addRandomGenerator(new FileTimeRandomGenerator())` registers it for the whole JVM instead.

### Validating JDK types themselves (`--add-opens`)

Since JDK 16 the JDK refuses reflective access to packages its modules do not open. A field the JDK does not let
OpenPojo reach no longer stops a class from being read: rules work, and a warning names the field. A tester that has
to read or write it fails with a `ReflectionException` that names the flag that would open it, for example:

```
--add-opens java.base/java.time=ALL-UNNAMED
```

You only meet this when you validate JDK types themselves, or with OpenPojo and your classes on the module path: there
a class's module has to open its package to OpenPojo's module, and the flag ends in `=com.openpojo` in place of
`=ALL-UNNAMED`. Add `NoInaccessibleFieldsRule` to fail such a class in place of the warning. To open a package for
your tests, here or for the field types above:

```xml
<plugin>
  <artifactId>maven-surefire-plugin</artifactId>
  <configuration>
    <argLine>--add-opens java.base/java.time=ALL-UNNAMED</argLine>
  </configuration>
</plugin>
```

```groovy
test {
  jvmArgs '--add-opens', 'java.base/java.time=ALL-UNNAMED'
}
```

### Writing final fields (`--enable-final-field-mutation`)

JDK 26 ([JEP 500](https://openjdk.org/jeps/500)) warns when code writes a final field through reflection, and a later
JDK will deny it by default. OpenPojo's own testers never write final fields: `GetterTester` and the other testers set
them through the constructor instead. Only your own code calling `PojoField.set` on a final field writes one. OpenPojo
logs a single warning the first time, and if the JDK denies the write, the exception names the flag that allows it:

```
--enable-final-field-mutation=ALL-UNNAMED
```

With OpenPojo on the module path, the flag names its module, `com.openpojo`, in place of `ALL-UNNAMED`.

No JDK allows writing a `static final` field, or a record's field, through reflection.

For more examples and the tutorials see the [Wiki](https://github.com/OpenPojo/openpojo/wiki). To build OpenPojo or
send a change, see [CONTRIBUTING.md](CONTRIBUTING.md).
