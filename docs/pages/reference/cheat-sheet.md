# Cheat sheet

The snippets you'll reach for, each from a test that runs on every build.

## Add OpenPojo

=== "Maven"

    ```xml
    <dependency>
      <groupId>com.openpojo</groupId>
      <artifactId>openpojo</artifactId>
      <version>1.0.0</version>
      <scope>test</scope> <!-- drop the scope for @BusinessKey in your own code -->
    </dependency>
    ```

=== "Gradle"

    ```groovy
    testImplementation 'com.openpojo:openpojo:1.0.0' // implementation, for @BusinessKey in your own code
    ```

For abstract classes and `withAccessorsCheckedByBytecode()`, add `org.ow2.asm:asm` 9.x to the test classpath; the
bytecode check needs [one as new as your class files](../guides/newer-jdks.md#asm-for-newer-class-files).

## Test a package

```java
--8<-- "tutorial/WholePackageTest.java:test"
```

## Test one class

```java
--8<-- "tutorial/FirstTest.java:test"
```

## Choose the classes

```java
--8<-- "tutorial/FiltersTest.java:filters"
```

All filters: [reference](rules-and-testers.md#filters).

## Test equals and hashCode

```java
--8<-- "tutorial/EqualsTest.java:test"
```

Leave a field alone, such as a cached hash code:

```java
--8<-- "EqualsAndHashCodeTest.java:skip"
```

## Identity with @BusinessKey

```java
--8<-- "tutorial/catalog/Product.java:class"
```

```java
--8<-- "tutorial/catalog/Product.java:identity"
```

## Repeat a run

A failure names its validator's seed. Build the validator with it:

```java
--8<-- "tutorial/ReadingFailuresTest.java:seed"
```

## Make a type OpenPojo can't

```java
--8<-- "tutorial/shipping/TrackingNumberGenerator.java:class"
```

## Configure one validator

```java
--8<-- "CheatSheetTest.java:configure"
```

Each setting affects only this validator, while it runs.

`FileTimeRandomGenerator`: [Running on newer JDKs](../guides/newer-jdks.md#a-type-openpojo-cant-make).

## Write a rule

```java
--8<-- "tutorial/NoDateFieldsRule.java:class"
```
