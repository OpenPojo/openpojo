# 2. A whole package

<div class="op-step" markdown><span class="op-time">2 min</span></div>

```java
--8<-- "tutorial/WholePackageTest.java:test"
```

New classes are tested the day they're added. The count catches a filter that drops too much.

??? info "Go deeper: choose the classes"

    A class is tested only if every filter lets it through. A lambda is a filter:

    ```java
    --8<-- "tutorial/WholePackageTest.java:filters"
    ```

    `validateRecursively` covers sub-packages too. All filters: [reference](../reference/rules-and-testers.md#filters).
