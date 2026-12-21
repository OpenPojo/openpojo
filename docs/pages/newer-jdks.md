# Running on newer JDKs

Testing your own classes needs no JVM flags, on any JDK from 8 to 27. You only need this page if you see one of these:

| You see | Go to |
|---|---|
| `OpenPojo cannot make a [...]` | [A type OpenPojo can't make](#a-type-openpojo-cant-make) |
| A warning that a field was skipped, naming `--add-opens` | [Testing JDK classes](#testing-jdk-classes) |
| A warning or error naming `--enable-final-field-mutation` | [Writing final fields](#writing-final-fields) |

## A type OpenPojo can't make

To test a class, OpenPojo makes a random value for each field and constructor argument. It knows the common JDK types,
and makes your own types through their constructors.

From JDK 16, it can't call the constructors of some JDK classes, such as `FileTime`, `Matcher` or
`java.util.logging.Level`. A few others refuse random arguments on every JDK, such as `ZipFile`, which needs a real
file.

Tell it how, with a generator:

```java
--8<-- "newerjdks/FileTimeRandomGenerator.java:class"
```

and give that to the validator:

```java
--8<-- "NewerJdksTest.java:generator"
```

To use it in every test in the JVM, call `RandomFactory.addRandomGenerator(new FileTimeRandomGenerator())` instead.

??? note "All the types this affects"

    **From JDK 16**, a JDK class with no public constructor that OpenPojo has no generator for, such as:

    - `java.nio.file.attribute.FileTime`, `java.util.regex.Matcher`
    - `java.util.logging.Level` and `Logger`
    - `java.time.temporal.ValueRange`, `java.time.zone.ZoneRules`
    - `JapaneseDate`, `MinguoDate` and `ThaiBuddhistDate` of `java.time.chrono`
    - `java.lang.Package`, `java.net.NetworkInterface`, `java.security.KeyStore`

    Register a generator, or pass the `--add-opens` flag the failure names.

    **From JDK 16**, JDK-internal types, such as the Kerberos types in `sun.security.krb5`. Only the flag the failure
    names works for these.

    **On any JDK**, types whose constructor refuses random arguments: `ZipFile`, `JarFile`, `GZIPInputStream` and
    `RandomAccessFile` always, and `CountDownLatch` for some seeds, as its count can't be negative. Register a
    generator; no flag helps.

## Testing JDK classes

From JDK 16, the JDK keeps its private fields out of reach. When you validate a JDK class itself, OpenPojo skips those
fields and logs a warning with the flag that would open them.

To fail instead of skipping, add a rule:

```java
--8<-- "NewerJdksTest.java:rule"
```

To open the package, give your tests the flag from the message:

=== "Maven"

    ```xml
    <plugin>
      <artifactId>maven-surefire-plugin</artifactId>
      <configuration>
        <argLine>--add-opens java.base/java.time=ALL-UNNAMED</argLine>
      </configuration>
    </plugin>
    ```

=== "Gradle"

    ```groovy
    test {
      jvmArgs '--add-opens', 'java.base/java.time=ALL-UNNAMED'
    }
    ```

## Writing final fields

OpenPojo sets final fields through the constructor, so its testers never need a flag.

Only your own call to `PojoField.set` on a final field writes one. JDK 26 warns about that, and a later JDK will refuse
it ([JEP 500](https://openjdk.org/jeps/500)). Allow it with:

```text
--enable-final-field-mutation=ALL-UNNAMED
```

No JDK allows it for a `static final` field.
