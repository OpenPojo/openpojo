# Running on newer JDKs

Your own classes need no JVM flags, on JDK 8 to 27. This page is for three messages:

| You see | Go to |
|---|---|
| `OpenPojo cannot make a [...]` | [A type OpenPojo can't make](#a-type-openpojo-cant-make) |
| A warning that a field was skipped, naming `--add-opens` | [Testing JDK classes](#testing-jdk-classes) |
| A warning or error naming `--enable-final-field-mutation` | [Writing final fields](#writing-final-fields) |

## A type OpenPojo can't make

From JDK 16, the JDK won't let OpenPojo call some constructors, such as `FileTime`'s. Add a generator:

```java
--8<-- "newerjdks/FileTimeRandomGenerator.java:class"
```

```java
--8<-- "NewerJdksTest.java:generator"
```

For every test in the JVM: `RandomFactory.addRandomGenerator(new FileTimeRandomGenerator())`.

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

Validating a JDK class itself, from JDK 16: its private fields are skipped, with a warning naming the flag. To fail
instead:

```java
--8<-- "NewerJdksTest.java:rule"
```

To open them, pass the flag:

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

OpenPojo's testers never write final fields. Your own `PojoField.set` on one does: JDK 26 warns, later JDKs refuse
([JEP 500](https://openjdk.org/jeps/500)). Allow it with:

```text
--enable-final-field-mutation=ALL-UNNAMED
```

Never for `static final` fields.
