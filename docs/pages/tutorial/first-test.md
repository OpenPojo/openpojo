# 1. First test

<div class="op-step" markdown><span class="op-time">3 min</span></div>

```java
--8<-- "tutorial/FirstTest.java:test"
```

??? example "Customer.java"

    ```java
    --8<-- "tutorial/shop/Customer.java:class"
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
Setter test failed, non equal value for field=[... Address.city ...]
  (random values from -Dopenpojo.random.seed=-8960357551480358941) expected:<BAkkAO> but was:<null>
```

The seed repeats the run:

```bash
mvn test -Dopenpojo.random.seed=-8960357551480358941
```

??? info "Go deeper: every problem at once"

    One failure lists everything, grouped by class:

    ```text
    2 violations in 2 classes:
    com.example.tutorial.mistakes.Address
      - Setter test failed, non equal value for field=[... Address.city ...]
    com.example.tutorial.mistakes.Money
      - Getter returned non equal value for field=[... Money.amount ...] built through argument [0] of constructor [...]

    Random values from ValidatorBuilder.withSeed(42).
    ```

    Pin one validator's seed while you debug:

    ```java
    --8<-- "tutorial/ReadingFailuresTest.java:seed"
    ```

    Why a seed repeats a run: [Validation, inside](../how-it-works/validation.md).
