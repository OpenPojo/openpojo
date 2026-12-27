# Upgrading from 0.9.1

1. Change the version to `1.0.0`.
2. If you use ASM, move `org.ow2.asm:asm` to 9.x.
3. Recompile, and run your tests.

Most projects are done. A new failure is often a real bug 0.9.1 missed:

| You see | Go to |
|---|---|
| Code that no longer compiles, or `NoSuchMethodError` | [Changed API](#changed-api) |
| A failure that says ASM is missing or too old | [Abstract classes](#abstract-classes) |
| `Cannot open [...] with ASM [...]` | [ASM for newer class files](newer-jdks.md#asm-for-newer-class-files) |
| A `GetterTester` failure that names a constructor argument | [Getters of final fields](#getters-of-final-fields) |
| A failure on a method like `size()` or `name(..)` | [Methods named after a field](#methods-named-after-a-field) |
| A getter or setter failure in a class 0.9.1 passed | [Accessors that passed by chance](#accessors-that-passed-by-chance) |
| A class that fails every run, where 0.9.1 passed it on some or all | [Which constructor](#which-constructor) |
| `No classes to validate` or `No classes were validated` | [Runs that validated nothing](#runs-that-validated-nothing) |
| `has classes that cannot be loaded` | [Classes that cannot be loaded](#classes-that-cannot-be-loaded) |
| A test that checks OpenPojo's message fails | [Several violations at once](#several-violations-at-once) |
| OpenPojo's log output moved or is missing | [Logging](#logging) |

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

All of them: [changelog](../reference/changelog.md). `AttributeHelper.registerFieldPrefix` is deprecated: use
`ValidatorBuilder.withFieldPrefix(..)`.

`AttributeHelper`, `Log4J2Logger` and `SLF4JLogger` are themselves deprecated in 1.0.0, with the other types that 2.0
removes. They work until 2.0, and javac warns where your code names one. The changelog's "Deprecated" section lists
every one of them with what to use instead. If your build fails on warnings, move off them first, or add
`@SuppressWarnings("deprecation")` where nothing replaces one yet.

## Abstract classes

Without ASM, 0.9.1 skipped them quietly; 1.0.0 fails. Add `org.ow2.asm:asm` 9.x, any release of it, or leave them
out:

```java
--8<-- "UpgradingTest.java:concrete"
```

An abstract field type? Register a [generator](newer-jdks.md#a-type-openpojo-cant-make) instead.

## Getters of final fields

The getter doesn't return what the constructor stored. Fix the getter.

## Methods named after a field

`name()` and `name(..)` now count as accessors of `name`, as in records. If `size()` isn't your field's getter:

```java
--8<-- "UpgradingTest.java:accessors"
```

## Accessors that passed by chance

Each getter and setter is now tested with two values that differ. A `boolean` setter that stores nothing passed 0.9.1
about half the time; now it fails every time. Fix the accessor, or skip the field: `new SetterTester("field")`.

Both values go to the same instance. So a setter that may be called once, or a getter that caches, fails too: skip
that field.

## Which constructor

Of constructors with the same number of parameters, 0.9.1 used the one the JVM listed first, which can change from
run to run. Now it is [the same one](../how-it-works/random-values.md) every time: `Money(String)` before
`Money(BigDecimal)`. For a plain instance, a constructor that takes the class itself, such as a copy constructor, is
used only when no other can be called; 0.9.1 used it when it was the shortest. If the one used throws on a random value,
the class fails every time: leave it out of the run. As a field's type, register a
[generator](newer-jdks.md#a-type-openpojo-cant-make) for it.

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

One failure now lists every problem. To stop at the first:

```java
--8<-- "UpgradingTest.java:first"
```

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
