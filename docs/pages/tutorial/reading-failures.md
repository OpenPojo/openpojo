# 2. When it fails

<div class="op-step" markdown><span class="op-time">3 min</span> You'll learn: the report, and repeating a run</div>

A copy-and-paste slip in `Address`:

```java
--8<-- "tutorial/mistakes/Address.java:bug"
```

The test from step 1, run on `Address`, fails:

```text
Setter test failed, non equal value for field=[... Address.city ...]
  (random values from -Dopenpojo.random.seed=-8960357551480358941) expected:<BAkkAO> but was:<null>
```

Read it as: *`setCity` was given `BAkkAO`, but the field `city` still held `null`*.

## Repeat the run

The values are random, but the seed at the end of the message repeats them. Pass it to the test JVM:

```bash
mvn test -Dopenpojo.random.seed=-8960357551480358941
```

Or fix the seed of one validator in code, while you debug:

```java
--8<-- "tutorial/ReadingFailuresTest.java:seed"
```

## Several problems

When a run finds more than one problem, you get them all in one failure, grouped by class:

```text
2 violations in 2 classes:
com.example.tutorial.mistakes.Address
  - Setter test failed, non equal value for field=[... Address.city ...]
com.example.tutorial.mistakes.Money
  - Getter returned non equal value for field=[... Money.amount ...] built through argument [0] of constructor [...]

Random values from ValidatorBuilder.withSeed(42).
```

!!! tip "Recap"

    Every failure names the field and the seed. Look up any message in
    [Troubleshooting](../troubleshooting.md).
