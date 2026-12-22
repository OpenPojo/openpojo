# 3. Immutable classes

<div class="op-step" markdown><span class="op-time">3 min</span></div>

```java
--8<-- "tutorial/money/Money.java:class"
```

Same test, no setters needed:

```java
--8<-- "tutorial/ImmutableTest.java:test"
```

```mermaid
flowchart LR
  A["random a, c"] --> N["new Money(a, c)"] --> G(["getAmount() == a ?<br/>getCurrency() == c ?"])
```

Final fields are filled through the constructor, never written, so no JVM flags.

??? example "Records work as they are"

    ```java
    --8<-- "records/Point.java:record"
    ```

    ```java
    --8<-- "RecordsTest.java:test"
    ```

??? failure "A getter that rounds fails"

    ```java
    --8<-- "tutorial/mistakes/Money.java:getter"
    ```

    ```text
    Getter returned non equal value for field=[... Money.amount ...] built through argument [0] of constructor [...]
      expected:<0.1992680718787585> but was:<0.20>
    ```

    Round in the constructor instead.
