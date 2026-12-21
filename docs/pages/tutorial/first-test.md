# 1. Your first test

<div class="op-step" markdown><span class="op-time">3 min</span> You'll learn: rules and testers</div>

Here is a customer:

```java
--8<-- "tutorial/shop/Customer.java:class"
```

And here is its test:

```java
--8<-- "tutorial/FirstTest.java:test"
```

Run it. It passes. It checked that:

- every field has a getter and a setter: that's what the **rules** do; they look at how the class is built,
- each setter stores what it's given, and each getter returns what's stored: that's what the **testers** do; they make
  an instance, fill it with random values and call its methods.

Add a field to `Customer` and forget its getter: the test fails. You never update the test.

!!! tip "Recap"

    `ValidatorBuilder` takes rules and testers; `validate` runs them on a class.
