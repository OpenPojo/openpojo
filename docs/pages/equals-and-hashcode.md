# Testing equals and hashCode

`EqualsAndHashCodeTester` tests the `equals` and `hashCode` your classes already have: written by hand, by your IDE, by
Lombok, or a record's. There is no setup per class.

```java
--8<-- "EqualsAndHashCodeTest.java:test"
```

A class that doesn't override `equals` is skipped.

!!! tip "Rather not write them at all?"

    See [Identity](identity.md).

## What it catches

This class compares the amount, but hashes the currency too:

```java
--8<-- "equality/BrokenMoney.java:class"
```

```text
[com.example.equality.BrokenMoney] hashCode() changed with field [currency], which equals() ignores; ...
```

It also fails a class when:

- a field is compared with `==` instead of `equals`
- `equals` answers differently in the other direction
- `equals(null)`, or `equals` with another type, returns true or throws
- the hash code changes while the object doesn't

## How it works

```mermaid
flowchart TD
  A["Baseline<br/>random values"] --> B["Copy<br/>equal but separate values"]
  A --> C["One variation per field<br/>only that field differs"]
  B --> D["Must be equal,<br/>with the same hash code"]
  C --> E{Equal to the baseline?}
  E -- no --> F["The field takes part in equals"]
  E -- yes --> G["equals ignores the field:<br/>the hash code must not change"]
```

Inherited fields count too. A final field is varied through the constructor, never written, so immutable classes and
records need no JVM flag.

## See which fields take part

The tester logs it for each class, at INFO:

```text
Class [com.example.equality.BrokenMoney] takes part in equals(): [amount]; equals() ignores [currency]
```

With `java.util.logging`, OpenPojo's INFO messages are at `FINE`, which is off by default.

## Fail on a forgotten field

When every field should take part in `equals`, say so with `strict()`. A field added later and left out of `equals`
then fails the test:

```java
--8<-- "EqualsAndHashCodeTest.java:strict"
```

`strict()` also fails on a field the tester could not vary, which is otherwise a warning.

## Leave a field alone

A cached hash code isn't part of the object's identity:

```java
--8<-- "equality/Route.java:class"
```

Name the field, and the tester never fills or varies it. `strict()` accepts it too:

```java
--8<-- "EqualsAndHashCodeTest.java:skip"
```

Do the same for an array in a record, which a record's `equals` compares by reference.

## Catch one without the other

The tester only runs on classes that override `equals`. Add `EqualsAndHashCodeMatchRule` to fail a class that overrides
one of the two methods and not the other:

```java
--8<-- "EqualsAndHashCodeTest.java:rule"
```
