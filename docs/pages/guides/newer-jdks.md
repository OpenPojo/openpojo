# Running on newer JDKs

Your own classes need no JVM flags on the class path, on JDK 8 to 27. This page is for five messages:

| You see | Go to |
|---|---|
| `OpenPojo cannot make a [...]` | [A type OpenPojo can't make](#a-type-openpojo-cant-make); if it goes on `with its business keys set`, [A final business key left null](upgrading.md#a-final-business-key-left-null) |
| A warning that OpenPojo cannot reach a field, naming `--add-opens` | [Testing JDK classes](#testing-jdk-classes) |
| A failure that `OpenPojo cannot reach` a field of your own class | [Your classes on the module path](#your-classes-on-the-module-path) |
| A warning or error naming `--enable-final-field-mutation` | [Writing final fields](#writing-final-fields) |
| `Cannot open [...] with ASM [...]` and `Unsupported class file` | [ASM for newer class files](#asm-for-newer-class-files) |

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

Validating a JDK class itself, from JDK 16: the JDK does not let OpenPojo reach its private fields. That no longer
stops the class from being read: rules work, and a warning names each field. A tester that has to read or write one
fails and names the flag. To fail the class in place of the warning:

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

## Your classes on the module path

With OpenPojo and your classes on the module path, OpenPojo reaches the private fields of a class only when the
class's module opens its package to OpenPojo's module, `com.openpojo`. Where it doesn't, the testers that read or
write a field fail, naming the flag that opens the package:

```text
--add-opens shop/shop.model=com.openpojo
```

`opens shop.model to com.openpojo;` in the module's `module-info.java` does the same.

In a Maven build whose `module-info.java` does not require OpenPojo, Surefire runs your module on the module path
and OpenPojo on the class path. The flag the failure names then ends in `=ALL-UNNAMED`. `opens shop.model;` in
`module-info.java` opens the package there too; `opens shop.model to com.openpojo;` does not.

## Writing final fields

OpenPojo's testers never write final fields. Your own `PojoField.set` on one does: from JDK 26 the JDK warns, and a
later JDK will refuse ([JEP 500](https://openjdk.org/jeps/500)). Allow it with:

```text
--enable-final-field-mutation=ALL-UNNAMED
```

With OpenPojo on the module path, name its module in place of `ALL-UNNAMED`: `com.openpojo`. The JDK's warning names
the flag for your setup, and so does OpenPojo's exception once the JDK refuses.

Never for `static final` fields, or for the fields of a record.

## ASM for newer class files

An abstract class is tested with any ASM 9: its subclass is generated without reading its class file. Only
`ValidatorBuilder.withAccessorsCheckedByBytecode()` reads class files, those of the classes whose accessors it checks.
ASM reads class files up to the Java release it was made for, and an older one, often brought in by another
dependency, cannot open a newer class:

```text
Cannot read the bytecode of [com.example.Shape.getName] to tell whether it is the getter of field [name]: Cannot open
[class com.example.Shape] with ASM [9.0]: java.lang.IllegalArgumentException: Unsupported class file major version 65.
Put an ASM 9 that reads this class file on the test classpath, or validate without withAccessorsCheckedByBytecode()
```

Put an ASM on the test classpath that is at least as new as the Java release your classes are compiled for:

| Class files of | Major version | ASM |
|---|---|---|
| Java 16 and older | up to 60 | 9.0 |
| Java 17 | 61 | 9.1 |
| Java 18 | 62 | 9.2 |
| Java 19 | 63 | 9.3 |
| Java 20 | 64 | 9.4 |
| Java 21 | 65 | 9.5 |
| Java 22 | 66 | 9.6 |
| Java 23 | 67 | 9.7 |
| Java 24 | 68 | 9.7.1 |
| Java 25 | 69 | 9.8 |
| Java 26 | 70 | 9.9 |
| Java 27 | 71 | 9.10 |
| Java 28 | 72 | 9.11 |

The JDK's own class files are not read, so the JDK your tests run on does not matter here.
