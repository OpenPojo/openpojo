# Getting started

## Add OpenPojo

=== "Maven"

    ```xml
    <dependency>
      <groupId>com.openpojo</groupId>
      <artifactId>openpojo</artifactId>
      <version>1.0.0</version>
      <scope>test</scope>
    </dependency>
    ```

=== "Gradle"

    ```groovy
    testImplementation 'com.openpojo:openpojo:1.0.0'
    ```

It has no required dependencies. To test abstract classes, also add `org.ow2.asm:asm` 9.x.

## Write one test for the package

Say `com.example.shop` holds classes like this one:

```java
--8<-- "shop/Customer.java:class"
```

This test checks them all, with JUnit 4 here; any test framework works:

```java
--8<-- "GettingStartedTest.java:test"
```

??? note "Imports"

    ```java
    --8<-- "GettingStartedTest.java:imports"
    ```

- **Rules** look at how a class is built: does each field have a getter?
- **Testers** make instances, fill them with random values and use them: does the getter return the field?

## See it catch a bug

Break the setter, and remove `getEmail()`:

```java
--8<-- "broken/Customer.java:bug"
```

The test fails once, with everything it found (shortened here):

```text
2 violations in 1 class:
com.example.broken.Customer
  - [... Customer.email ...] is missing a getter
  - Setter test failed, non equal value for field=[... Customer.name ...] expected:<AXDgPkEG> but was:<null>

Random values from -Dopenpojo.random.seed=42.
```

To get the same random values again, pass that flag to the JVM that runs your tests:

```bash
mvn test -Dopenpojo.random.seed=42
```

## What happens in a run

```mermaid
flowchart LR
  A[Package] --> B[Filters]
  B --> C[Classes]
  C --> D["Every rule"]
  D --> E["Every tester,<br/>on random instances"]
  E --> F{Violations?}
  F -- none --> G[Pass]
  F -- some --> H["One failure<br/>listing them all"]
```

## Choose the classes

If your tests share the package, leave them out with a filter. `validateRecursively` also covers the packages below:

```java
--8<-- "GettingStartedTest.java:filter"
```

One class:

```java
--8<-- "GettingStartedTest.java:one"
```

A filter that drops too much leaves classes untested without a word. Count them, to be sure:

```java
--8<-- "GettingStartedTest.java:count"
```

## Records

The same test works on records. A record's accessors are its getters, and its final fields need no setters:

```java
--8<-- "records/Point.java:record"
```

```java
--8<-- "RecordsTest.java:test"
```

## Next

- [Test `equals` and `hashCode`](equals-and-hashcode.md)
- [Run on newer JDKs](newer-jdks.md), if a field's type can't be made
