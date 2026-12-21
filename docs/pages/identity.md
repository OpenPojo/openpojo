# Identity

Mark the fields that make an object unique with `@BusinessKey`, and let `BusinessIdentity` do `equals`, `hashCode` and
`toString`:

```java
--8<-- "identity/Person.java:class"
```

```java
--8<-- "IdentityTest.java:use"
```

Your production code uses this, so OpenPojo must be more than a test dependency:

=== "Maven"

    ```xml
    <dependency>
      <groupId>com.openpojo</groupId>
      <artifactId>openpojo</artifactId>
      <version>1.0.0</version>
    </dependency>
    ```

=== "Gradle"

    ```groovy
    implementation 'com.openpojo:openpojo:1.0.0'
    ```

## Choose the keys

| Annotation | Meaning |
|---|---|
| `@BusinessKey` | Must have a value |
| `@BusinessKey(required = false)` | May be null. Two nulls are equal |
| `@BusinessKey(composite = true)` | One of a group: at least one of the class's composite keys must have a value |
| `@BusinessKey(caseSensitive = false)` | Text that ignores case. Combines with the others |

A contact here needs an email or a phone number, and may have an extension:

```java
--8<-- "identity/Contact.java:keys"
```

`composite` says which fields may be null, not which are compared: two contacts are equal only when all three match.

## What happens on a call

```mermaid
flowchart TD
  A["a.equals(b)"] --> B["BusinessIdentity.areEqual(a, b)"]
  B --> C{"Same class,<br/>neither null?"}
  C -- no --> F[false]
  C -- yes --> D{"Required keys<br/>have values?"}
  D -- no --> X["throws BusinessException"]
  D -- yes --> E["Compare every key,<br/>inherited ones too"]
```

Good to know:

- **An incomplete object throws** from `equals` and `hashCode`, so it can't slip into a set or a cache:

    ```java
    --8<-- "IdentityTest.java:incomplete"
    ```

- **A subclass instance is never equal** to one of its parent, even with the same keys. That includes the proxies some
  frameworks generate.
- **Arrays** are compared by what they hold.
- **`toString` prints every field**, not only the keys. Write your own if a field is secret.
- **Don't change a key** while the object is in a `HashSet` or is a `HashMap` key: its hash code changes with it.

## Test it

```java
--8<-- "IdentityTest.java:test"
```
