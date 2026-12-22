# 6. Extend it

<div class="op-step" markdown><span class="op-time">4 min</span></div>

## Your types

A `TrackingNumber` rejects random text, so testing `Shipment` fails:

```text
[public com.example.tutorial.shipping.TrackingNumber(java.lang.String)] threw
  java.lang.IllegalArgumentException: not a tracking number: 3C
```

Teach OpenPojo to make one:

```java
--8<-- "tutorial/shipping/TrackingNumberGenerator.java:class"
```

```java
--8<-- "tutorial/GeneratorTest.java:test"
```

??? example "TrackingNumber.java"

    ```java
    --8<-- "tutorial/shipping/TrackingNumber.java:class"
    ```

Where OpenPojo looks for a value: [Random values, inside](../how-it-works/random-values.md).

## Your rules

```java
--8<-- "tutorial/NoDateFieldsRule.java:class"
```

```java
--8<-- "tutorial/RuleTest.java:test"
```

```text
[issued] is a java.util.Date; use java.time instead
```

A tester is the same: implement `Tester`.

!!! success "Done"

    Keep the [cheat sheet](../reference/cheat-sheet.md) close.
