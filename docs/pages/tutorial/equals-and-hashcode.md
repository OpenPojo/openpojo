# 5. equals and hashCode

<div class="op-step" markdown><span class="op-time">3 min</span> You'll learn: testing the equals and hashCode you have</div>

`Money` has an `equals` and `hashCode`, as an IDE writes them:

```java
--8<-- "tutorial/money/Money.java:equals"
```

Test them:

```java
--8<-- "tutorial/EqualsTest.java:test"
```

`EqualsAndHashCodeTester` makes two equal instances, then one that differs in each field in turn, and checks every rule
of the `equals` contract along the way. `strict()` also fails when a field doesn't take part in `equals`, so a field
added later can't be forgotten.

## A forgotten field

```java
--8<-- "tutorial/mistakes/Money.java:equals"
```

```text
[com.example.tutorial.mistakes.Money] hashCode() changed with field [currency], which equals() ignores
```

Two amounts in different currencies are equal here, but hash differently: a `HashSet` would hold both.

!!! tip "Recap"

    One tester, no setup per class. More in the [equals and hashCode guide](../guides/equals-and-hashcode.md).
