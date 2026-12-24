# 2. A whole package

<div class="op-step" markdown><span class="op-time">2 min</span></div>

```java
--8<-- "tutorial/WholePackageTest.java:test"
```

New classes are tested the day they're added. A run that selects no class fails on its own, so the count isn't
needed for that: it catches a filter that drops some.

??? info "Go deeper: choose the classes"

    A class is tested only if every filter lets it through. A lambda is a filter:

    ```java
    --8<-- "tutorial/FiltersTest.java:filters"
    ```

    `validateRecursively` covers sub-packages too. All filters: [reference](../reference/rules-and-testers.md#filters).
