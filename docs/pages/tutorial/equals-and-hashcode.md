# 4. equals and hashCode

<div class="op-step" markdown><span class="op-time">3 min</span></div>

```java
--8<-- "tutorial/EqualsTest.java:test"
```

Works on any `equals`: hand-written, IDE, Lombok or a record's. The tester varies one field at a time:

```mermaid
flowchart LR
  B["baseline"] --> C["equal copy"] --> E(["equal, same hashCode"])
  B --> V["change one field"]
  V -- "not equal" --> Q(["field is in equals"])
  V -- "still equal" --> H(["hashCode unchanged"])
```

```java
--8<-- "tutorial/mistakes/Money.java:equals"
```

```text
[com.example.tutorial.mistakes.Money] hashCode() changed with field [currency], which equals() ignores
```

??? info "Go deeper: `strict()`, skipped fields, the matching rule"

    `strict()` fails a field left out of `equals`, so a field added later can't be forgotten:

    ```java
    --8<-- "EqualsAndHashCodeTest.java:strict"
    ```

    Name a field the tester should leave alone, such as a cached hash code:

    ```java
    --8<-- "EqualsAndHashCodeTest.java:skip"
    ```

    The tester skips classes without `equals`. This rule fails a class with one method and not the other:

    ```java
    --8<-- "EqualsAndHashCodeTest.java:rule"
    ```

    What the tester doesn't check: [reference](../reference/rules-and-testers.md#equals-and-hashcode).
