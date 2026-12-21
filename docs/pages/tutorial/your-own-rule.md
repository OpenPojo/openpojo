# 8. Your own rule

<div class="op-step" markdown><span class="op-time">3 min</span> You'll learn: writing a rule</div>

Your team uses `java.time`, never `java.util.Date`. Make that a rule:

```java
--8<-- "tutorial/NoDateFieldsRule.java:class"
```

Add it to a validator like any other rule:

```java
--8<-- "tutorial/RuleTest.java:test"
```

An old invoice class with a `Date` field fails:

```text
[issued] is a java.util.Date; use java.time instead
```

`Violations` collects every problem the rule finds, so all of them are reported, not only the first. A tester is
written the same way: implement `Tester`, with `run(PojoClass, Violations)`, and `Violations.run(this, pojoClass)`.

!!! success "You're done"

    You can test a whole model in a few lines, read what fails and extend OpenPojo where you need to. Keep the
    [cheat sheet](../reference/cheat-sheet.md) at hand.
