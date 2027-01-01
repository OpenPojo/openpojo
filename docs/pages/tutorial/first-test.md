# 1. First test

<div class="op-step" markdown><span class="op-time">3 min</span></div>

=== "JUnit 4"

    ```java
    --8<-- "tutorial/FirstTest.java:test"
    ```

=== "JUnit 5"

    ```java
    --8<-- "tutorial/junit5/FirstTest.java:test"
    ```

A JUnit 4 `@Test` in a JUnit 5 build may never run: without the vintage engine, Maven's Surefire 3.5 reports
0 tests and a green build.

Five of these imports come from packages named `impl`. They are API: [Compatibility](../reference/compatibility.md).

??? example "Customer.java"

    ```java
    --8<-- "tutorial/shop/Customer.java:class"
    ```

??? example "Address.java"

    ```java
    --8<-- "tutorial/shop/Address.java:class"
    ```

**Rules** read the class. **Testers** run it, with random values:

```mermaid
flowchart LR
  subgraph S ["SetterTester"]
    direction LR
    V["random v"] --> SN["setName(v)"] --> F(["field == v ?"])
  end
  subgraph G ["GetterTester"]
    direction LR
    W["random w"] --> D["field = w"] --> GN(["getName() == w ?"])
  end
```

## When it fails

A copy-and-paste slip:

```java
--8<-- "tutorial/mistakes/Address.java:bug"
```

```text
Setter test failed, non equal value for field=[... Address.city ...]: [setCity(..)] changed field [street] to the
  value instead (random values from ValidatorBuilder.withSeed(-8960357551480358941L))
  expected:<pYiDRf6> but was:<null>
```

Each `ValidatorBuilder` makes a seed for its validators. Build the validator with the one the failure names to repeat
the run:

```java
--8<-- "tutorial/ReadingFailuresTest.java:seed"
```

??? info "Go deeper: every problem at once"

    One failure lists everything, grouped by class:

    ```text
    2 violations in 2 classes:
    com.example.tutorial.mistakes.Address
      - Setter test failed, non equal value for field=[... Address.city ...]: [setCity(..)] changed field [street] ...
    com.example.tutorial.mistakes.Money
      - Getter returned non equal value for field=[... Money.amount ...]

    Random values from ValidatorBuilder.withSeed(42L).
    ```

    Why a seed repeats a run: [Validation, inside](../how-it-works/validation.md).

    What these two testers don't check: [reference](../reference/rules-and-testers.md#getters-and-setters).
