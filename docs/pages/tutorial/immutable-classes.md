# 4. Immutable classes

<div class="op-step" markdown><span class="op-time">3 min</span> You'll learn: final fields, and records</div>

Money never changes after it's made:

```java
--8<-- "tutorial/money/Money.java:class"
```

The same test works:

```java
--8<-- "tutorial/ImmutableTest.java:test"
```

`SetterMustExistRule` doesn't ask a final field for a setter. `GetterTester` fills `amount` and `currency` through the
constructor, and checks that each getter returns what the constructor stored.

## A getter that changes the value

This getter rounds:

```java
--8<-- "tutorial/mistakes/Money.java:getter"
```

```text
Getter returned non equal value for field=[... Money.amount ...] built through argument [0] of constructor [...]
  expected:<0.1992680718787585> but was:<0.20>
```

If rounding is what you want, round in the constructor instead: then the field holds the rounded value.

## Records

A record needs nothing special. Its accessors, such as `x()`, are its getters:

```java
--8<-- "records/Point.java:record"
```

```java
--8<-- "RecordsTest.java:test"
```

!!! tip "Recap"

    No setters, no problem: OpenPojo uses the constructor and never writes a final field, so it needs no JVM flags.
