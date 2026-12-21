# 7. Random values

<div class="op-step" markdown><span class="op-time">3 min</span> You'll learn: your own random generator</div>

A shipment has a tracking number, which checks its format:

```java
--8<-- "tutorial/shipping/TrackingNumber.java:class"
```

Test `Shipment` as in step 1, and it fails:

```text
[public com.example.tutorial.shipping.TrackingNumber(java.lang.String)] threw
  java.lang.IllegalArgumentException: not a tracking number: 3C
```

OpenPojo makes a `TrackingNumber` the way it makes your other classes: through its constructor, with a random string.
Random text isn't a tracking number. Tell OpenPojo how to make one:

```java
--8<-- "tutorial/shipping/TrackingNumberGenerator.java:class"
```

Draw from `RandomSource.getRandom()`, as here, and the seed repeats your values too. Then give the generator to the
validator:

```java
--8<-- "tutorial/GeneratorTest.java:test"
```

`TrackingNumber` itself is left out: it rightly refuses random text, so it isn't a POJO to test this way.

!!! tip "Recap"

    A `RandomGenerator` makes the values of a type OpenPojo can't make on its own. `withRandomGenerator` uses it for
    one validator; `RandomFactory.addRandomGenerator` for every test in the JVM.
