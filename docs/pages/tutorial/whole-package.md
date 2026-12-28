# 2. A whole package

<div class="op-step" markdown><span class="op-time">2 min</span></div>

```java
--8<-- "tutorial/WholePackageTest.java:test"
```

New classes are tested the day they're added. A run that selects no class fails on its own, so the count isn't
needed for that: it catches a filter that drops some.

## A real package

A package of your own holds more than POJOs: its tests, builders, classes a tool generated. Each fails for a getter
or a setter it was never meant to have. Leave them out by name:

```java
--8<-- "tutorial/RealPackageTest.java:filters"
```

A builder isn't a POJO: it has a field for each value and no getters. Lombok's `@Builder` adds a class named
`…Builder` to each class it is on; for a `@Builder.Default` field that builder has two fields, such as
`currency$set` and `currency$value`.

??? info "Go deeper: choose the classes"

    A class is tested only if every filter lets it through. A lambda is a filter:

    ```java
    --8<-- "tutorial/FiltersTest.java:filters"
    ```

    `validateRecursively` covers sub-packages too. All filters: [reference](../reference/rules-and-testers.md#filters).
