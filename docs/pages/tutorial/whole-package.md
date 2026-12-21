# 3. A whole package

<div class="op-step" markdown><span class="op-time">3 min</span> You'll learn: validating a package, and filters</div>

The shop has four classes: `Customer`, `Address`, `Order` and `OrderLine`. One test covers them all, and the classes you
add later:

```java
--8<-- "tutorial/WholePackageTest.java:test"
```

- `FilterPackageInfo` leaves out `package-info`, which isn't a class you want tested.
- The second test counts the classes. A filter that drops too much leaves classes untested without a word; the count
  tells you.

## Choose what's tested

`validateRecursively` also covers the packages below. Pass any number of filters: a class is tested only if every filter
lets it through. A filter is a lambda:

```java
--8<-- "tutorial/WholePackageTest.java:filters"
```

Other ready-made filters, such as `FilterNonConcrete` for abstract classes, are in the
[reference](../reference/rules-and-testers.md#filters).

!!! tip "Recap"

    `validate(package, filters...)`, and a count to know what you tested.
