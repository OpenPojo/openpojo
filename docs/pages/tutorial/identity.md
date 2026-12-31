# 5. Identity

<div class="op-step" markdown><span class="op-time">3 min</span></div>

Mark what identifies a product:

```java
--8<-- "tutorial/catalog/Product.java:class"
```

```java
--8<-- "tutorial/catalog/Product.java:identity"
```

```java
--8<-- "tutorial/IdentityTutorialTest.java:use"
```

```mermaid
flowchart LR
  E["a.equals(b)"] --> B["BusinessIdentity"] --> K(["required keys set?"])
  K -- no --> X["BusinessException"]
  K -- yes --> C(["compare @BusinessKey fields"])
```

!!! warning "Production code uses it"

    Drop `<scope>test</scope>`, or use `implementation` in Gradle.

Test it:

```java
--8<-- "tutorial/IdentityTutorialTest.java:test"
```

??? info "Go deeper: optional and composite keys"

    | Annotation | Meaning |
    |---|---|
    | `@BusinessKey` | must have a value |
    | `@BusinessKey(required = false)` | may be null |
    | `@BusinessKey(composite = true)` | at least one of the group has a value |
    | `@BusinessKey(caseSensitive = false)` | text, ignoring case |

    ```java
    --8<-- "identity/Contact.java:keys"
    ```

??? warning "Go deeper: what to watch for"

    - An object missing a required key throws from `equals` and `hashCode`:

        ```java
        --8<-- "IdentityTest.java:incomplete"
        ```

    - A subclass is never equal to its parent, proxies included.
    - `toString` prints every field the class declares, static ones too, and none it inherits. Write your own if one
      is secret.
    - `toString` shows a constant of the class's own type, such as `Money.ZERO`, as
      `com.example.Money [@1b2c: ...]`. An instance field can still print that object in full once per call.
      Seeing the same object again gives the short form.
    - Don't change a key while the object is in a `HashSet`.

    Inside: [Identity, inside](../how-it-works/identity.md).
