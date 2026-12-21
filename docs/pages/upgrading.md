# Upgrading from 0.9.1

1. Change the version to `1.0.0`.
2. If you use ASM, move `org.ow2.asm:asm` to 9.x.
3. Recompile, and run your tests.

Most projects are done here. 1.0.0 also checks things 0.9.1 passed over, so a new failure is often a real bug. Find
yours:

| You see | Go to |
|---|---|
| Code that no longer compiles, or `NoSuchMethodError` | [Changed API](#changed-api) |
| A failure that says ASM is missing or too old | [Abstract classes](#abstract-classes) |
| A `GetterTester` failure that names a constructor argument | [Getters of final fields](#getters-of-final-fields) |
| A failure on a method like `size()` or `name(..)` | [Methods named after a field](#methods-named-after-a-field) |
| A test that checks OpenPojo's message fails | [Several violations at once](#several-violations-at-once) |
| OpenPojo's log output moved or is missing | [Logging](#logging) |

## Changed API

**`NoSuchMethodError` on `PojoClassFactory`.** Its methods now take any number of filters. Your source is fine;
recompile it, and any library that calls them.

**A class that is gone.** Packages named `internal` hold what only OpenPojo should use. Use these instead:

| 0.9.1 | 1.0.0 |
|---|---|
| `DefaultValidator` | `ValidatorBuilder` |
| `PojoClassImpl`, `PojoFieldFactory`, `PojoCache` and similar | `PojoClassFactory` |
| `DefaultRandomGeneratorService`, `random.dynamic` | `RandomFactory` |
| `AttributeHelper.getAttributeName` | `AttributeHelper.getFieldNameVariations`; the last entry is the same name |
| `Log4JLogger` | `Log4J2Logger` or `SLF4JLogger` |

The [changelog](https://github.com/OpenPojo/openpojo/blob/master/CHANGELOG.md) lists every one.

**A deprecation warning on `AttributeHelper.registerFieldPrefix`.** It still works, until 2.0. Use
`ValidatorBuilder.withFieldPrefix(..)`, which affects only that validator.

## Abstract classes

0.9.1 logged a warning and passed without testing them when ASM was missing. 1.0.0 fails. Add `org.ow2.asm:asm` 9.x, or
leave them out:

```java
--8<-- "UpgradingTest.java:concrete"
```

If the abstract type is a field's, not the class you test, register a
[generator](newer-jdks.md#a-type-openpojo-cant-make) for it instead.

## Getters of final fields

The getter doesn't return what the constructor stored. 0.9.1 could miss that. Fix the getter, or leave the class out.

## Methods named after a field

`name()` now counts as the getter of `name`, and `name(..)` as its setter, when there is no `getName()` or
`setName(..)`. That is how records work.

If a `size()` is not the getter of your field `size`, because it returns `items.size()`, tell OpenPojo:

```java
--8<-- "UpgradingTest.java:accessors"
```

## Several violations at once

A run now reports everything it found, not only the first problem. To go back:

```java
--8<-- "UpgradingTest.java:first"
```

## Logging

- **Log4j 1 is gone.** Use `Log4J2Logger`. To keep a Log4j 1.2 configuration, use `SLF4JLogger` with
  `slf4j-reload4j`.
- **Fewer warnings.** The class path scan now logs at DEBUG.
- **Renamed loggers.** Loggers of the classes that moved to `internal` packages moved with them. A setting on
  `com.openpojo` still covers them all.

## Clean up

**JVM flags.** Remove any `--add-opens` you added only to stop OpenPojo failing on `java.time` and similar fields. See
[Running on newer JDKs](newer-jdks.md) for the few cases that still need one.

**Repeated runs.** Running a tester again on a class now repeats the same random values. To try others, change the seed:

```java
--8<-- "UpgradingTest.java:seeds"
```

## Worth adding

- [`EqualsAndHashCodeTester`](equals-and-hashcode.md) tests `equals` and `hashCode` with no setup.
- Records and sealed types now work.
