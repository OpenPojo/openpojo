# 6. Identity

<div class="op-step" markdown><span class="op-time">4 min</span> You'll learn: equals and hashCode you don't write</div>

A product is identified by its SKU, whatever its name or price. Say so with `@BusinessKey`:

```java
--8<-- "tutorial/catalog/Product.java:class"
```

and hand `equals`, `hashCode` and `toString` to `BusinessIdentity`:

```java
--8<-- "tutorial/catalog/Product.java:identity"
```

Now:

```java
--8<-- "tutorial/IdentityTutorialTest.java:use"
```

`toString()` prints every field: `Product [@71d15f18: sku=MUG-01, name=Mug, price=9.99]`.

!!! warning "Your production code uses this"

    So OpenPojo is a regular dependency here, not only a test one: drop `<scope>test</scope>`, or use `implementation`
    in Gradle.

## Test it

```java
--8<-- "tutorial/IdentityTutorialTest.java:test"
```

`BusinessKeyMustExistRule` fails a class with no key that must have a value. `BusinessIdentityTester` fails a class whose
`equals` or `hashCode` doesn't call `BusinessIdentity`.

!!! tip "Recap"

    Mark the key fields; three one-line methods do the rest. More in the [Identity guide](../guides/identity.md):
    optional and composite keys, and what happens to an object without its key.
