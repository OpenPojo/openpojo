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

??? warning "Go deeper: values that leave something behind"

    A value OpenPojo has no generator for is made by calling a constructor, and some JDK constructors do more than
    make an object:

    | A field of type | Each value leaves |
    |---|---|
    | `java.util.Timer` | a thread that is not a daemon: it can keep a plain `main` from exiting |
    | `java.util.logging.FileHandler` | files such as `java0.log` and `java0.log.lck` in your home folder |
    | `FileOutputStream`, `FileWriter`, `PrintWriter`, `PrintStream` | an empty file named `openpojo-random-…` in the working folder |

    A generator of yours makes the value instead:

    ```java
    --8<-- "tutorial/shipping/TimerGenerator.java:class"
    ```

    ```java
    --8<-- "tutorial/GeneratorTest.java:timer"
    ```

## Your rules

```java
--8<-- "tutorial/NoDateFieldsRule.java:class"
```

```java
--8<-- "tutorial/RuleTest.java:test"
```

The shop has no `Date` field, so this passes. On a class with a field `private Date issued` it fails:

```text
[issued] is a java.util.Date; use java.time instead
```

A tester is the same: implement `Tester`.

!!! success "Done"

    Keep the [cheat sheet](../reference/cheat-sheet.md) close.
