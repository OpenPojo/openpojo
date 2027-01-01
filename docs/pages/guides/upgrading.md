# Upgrading from 0.9.1

1. Change the version to `1.0.0`. It needs Java 8 or later; 0.9.1 was compiled for Java 5.
2. If you use ASM, move `org.ow2.asm:asm` to 9.x.
3. Recompile, and run your tests.

Most projects are done. A new failure is often a real bug 0.9.1 missed:

| You see | Go to |
|---|---|
| Code that no longer compiles, or `NoSuchMethodError` | [Changed API](#changed-api) |
| `module not found: openpojo`, `Module openpojo not found` or `Unknown module: openpojo` | [Module name](#module-name) |
| A failure that says ASM is missing or too old | [Abstract classes](#abstract-classes) |
| An abstract class fails that 0.9.1 passed | [Abstract classes](#abstract-classes) |
| `Cannot open [...] with ASM [...]` | [ASM for newer class files](newer-jdks.md#asm-for-newer-class-files) |
| A `GetterTester` failure on a final field | [Getters of final fields](#getters-of-final-fields) |
| A failure on a method like `size()` or `name(..)` | [Methods named after a field](#methods-named-after-a-field) |
| A getter or setter failure in a class 0.9.1 passed | [Accessors that passed by chance](#accessors-that-passed-by-chance) |
| A class that fails every run, where 0.9.1 passed it on some or all | [Which constructor](#which-constructor) |
| `OpenPojo cannot make a [...] with its business keys set` | [A final business key left null](#a-final-business-key-left-null) |
| `No classes to validate` or `No classes were validated` | [Runs that validated nothing](#runs-that-validated-nothing) |
| `has classes that cannot be loaded` | [Classes that cannot be loaded](#classes-that-cannot-be-loaded) |
| A test that checks OpenPojo's message fails | [Several violations at once](#several-violations-at-once) |
| A test that expects `ReflectionException` gets `AssertionError` | [Several violations at once](#several-violations-at-once) |
| A stored hash code no longer matches, or text no longer equals a number | [Business keys that ignore case](#business-keys-that-ignore-case) |
| OpenPojo's log output moved or is missing | [Logging](#logging) |
| A build that pins OpenPojo's signing key refuses the jar | [Verifying a download](verifying-a-download.md) |

## Changed API

**`NoSuchMethodError` on `PojoClassFactory`.** Recompile, and any library that calls it.

**A class that is gone.** Use:

| 0.9.1 | 1.0.0 |
|---|---|
| `DefaultValidator` | `ValidatorBuilder` |
| `PojoClassImpl`, `PojoFieldFactory`, `PojoCache` and similar | `PojoClassFactory` |
| `DefaultRandomGeneratorService`, `random.dynamic` | `RandomFactory` |
| `AttributeHelper.getAttributeName` | `AttributeHelper.getFieldNameVariations`; the last entry is the same name |
| `Log4JLogger` | `Log4J2Logger` or `SLF4JLogger` |
| `CacheStorage`, `CacheStorageFactory` | a `java.util.Map` of your own |

All of them: [changelog](../reference/changelog.md). `AttributeHelper.registerFieldPrefix` is deprecated: use
`ValidatorBuilder.withFieldPrefix(..)`.

`AttributeHelper`, `Log4J2Logger` and `SLF4JLogger` are themselves deprecated in 1.0.0, with the other types that 2.0
removes. They work until 2.0, and javac warns where your code names one. The changelog's "Deprecated" section lists
every one of them with what to use instead. If your build fails on warnings, move off them first, or add
`@SuppressWarnings("deprecation")` where nothing replaces one yet.

## Module name

On the module path, OpenPojo's module is `com.openpojo`; 0.9.1's was `openpojo`, taken from the jar's name. Write
`com.openpojo` in `requires openpojo;`, in `opens .. to openpojo;` and in a flag that ends in `=openpojo`. Until then
the last two open nothing, and the run fails with `OpenPojo cannot make a [...]` or `OpenPojo cannot reach [...]`.

## Abstract classes

Without ASM, 0.9.1 skipped them quietly; 1.0.0 fails. With an ASM newer than 7.1, such as 8 or 9, 0.9.1 skipped them
too; with ASM 9 they are tested now, and can fail on what the testers find. Add `org.ow2.asm:asm` 9.x, any release of
it, and fix what the testers find, or leave them out:

```java
--8<-- "UpgradingTest.java:concrete"
```

An abstract field type? Register a [generator](newer-jdks.md#a-type-openpojo-cant-make) instead.

## Getters of final fields

The getter doesn't return what the constructor stored. Fix the getter. It is now read on a second instance too, built
through the constructor with the most parameters, where 0.9.1 read it on the plain instance alone.

## Methods named after a field

`name()` and `name(..)` now count as accessors of `name`, as in records. `GetterMustExistRule` and
`SetterMustExistRule` count them too: a class with only `name()` and `name(..)` passes both, where 0.9.1 said a getter
and a setter were missing. If `size()` isn't your field's getter:

```java
--8<-- "UpgradingTest.java:accessors"
```

## Accessors that passed by chance

Each getter and setter is now tested with two values that differ. A `boolean` setter that stores nothing passed 0.9.1
about half the time; now it fails every time. Fix the accessor, or skip the field: `new SetterTester("field")`.

Both values go to the same instance. So a getter that caches fails too: skip that field. A setter that may be called
once, or that only switches a flag on, still passes: a second value it refuses is tried on a new instance. A static
field is the exception, since a new instance shares it: skip that field if such a setter fails.

A final field is never written. Its getter is read on two instances, whose values can be the same, so a wrong getter
of a final `boolean` can still pass a run.

## Which constructor

Of constructors with the same number of parameters, 0.9.1 used the one the JVM listed first, which can change from
run to run. Now it is [the same one](../how-it-works/random-values.md) every time: `Money(String)` before
`Money(BigDecimal)`. For a plain instance, a constructor that takes the class itself, such as a copy constructor, is
used only when no other can be called; 0.9.1 used it when it was the shortest. If the one used throws on a random value,
the class fails every time: leave it out of the run. As a field's type, register a
[generator](newer-jdks.md#a-type-openpojo-cant-make) for it.

## A final business key left null

A no-argument constructor, kept for a JSON or persistence library, leaves a required final `@BusinessKey` null. 0.9.1
wrote a random value into the field. 1.0.0 never writes a final field: it makes a random value of such a type through
its constructor with the most parameters.

If that constructor doesn't set the key, or rejects random values, the run fails and tells you to add a generator:

```java
--8<-- "upgrading/PartNumberGenerator.java:class"
```

```java
--8<-- "UpgradingTest.java:key"
```

## Runs that validated nothing

A run that checked no class passed 0.9.1; now it fails. Check the package name and the filters; `validateRecursively`
covers sub-packages. A `package-info` alone, or an interface or enum with testers and no rules, is not a class
checked.

Validating one class at a time? Add `FilterSyntheticClasses`: a class the compiler makes, such as `Order$1`, is a run
of its own there.

## Classes that cannot be loaded

A class whose superclass, or the type of a field, is missing at run time was left out of a package run. Now
`validate("com.example")` fails and names each such class with the reason. Put the missing library on the test class
path.

`PojoClassFactory.getPojoClasses(..)` still leaves such a class out, with a warning, so a run over that list does not
fail for it. `PojoClassFactory.getPojoClass(..)` throws for such a class instead of returning null.

`equals` and `hashCode` through `BusinessIdentity` read fields only. A parent with a field of a missing type makes
them throw `NoClassDefFoundError`, where they compared without the parent's keys.

## Several violations at once

One failure now lists every problem, as one `AssertionError`. A run with a single problem still throws that problem
itself, a `ReflectionException` or a `BusinessException` for instance. So a test that expects such a type from a run
with two or more problems gets an `AssertionError`. To stop at the first, and get it as it is:

```java
--8<-- "UpgradingTest.java:first"
```

## Business keys that ignore case

The hash code of a `@BusinessKey(caseSensitive = false)` text changed where the text has one of 24 characters, among
them `İ`, `ı`, `µ`, `ſ` and `ς`, or a `Σ` that ends a word. A default locale with case rules of its own has another set:
in a Turkish or Azerbaijani one `I` changed and `İ` did not. Other text hashes as in 0.9.1. Equal keys now have equal
hash codes, in every locale. If you stored hash codes, or sent them to another JVM, compute them again.

A case-insensitive key that holds text equals only text now. `"5"` and the `Integer` 5, in a field of type `Object`,
were equal when the text was asked and not when the number was; now they are not.

## Logging

- Log4j 1 is gone: use `Log4J2Logger`, or `SLF4JLogger` with `slf4j-reload4j`.
- The class path scan logs at DEBUG.
- Loggers moved with their classes; `com.openpojo` still covers all.

## Clean up

Remove `--add-opens` flags added for OpenPojo; [a few cases](newer-jdks.md) still need one.

A tester run twice on a class now repeats its values. For others, change the seed:

```java
--8<-- "UpgradingTest.java:seeds"
```

## Worth adding

- [`EqualsAndHashCodeTester`](../tutorial/equals-and-hashcode.md), no setup.
- Records and sealed types.
