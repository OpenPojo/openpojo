# OpenPojo [![CI](https://github.com/OpenPojo/openpojo/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/OpenPojo/openpojo/actions/workflows/ci.yml) [![Coverage Status](https://coveralls.io/repos/github/OpenPojo/openpojo/badge.svg?branch=master)](https://coveralls.io/github/OpenPojo/openpojo?branch=master) [![Maven Central](https://img.shields.io/maven-central/v/com.openpojo/openpojo)](https://central.sonatype.com/artifact/com.openpojo/openpojo)
POJO Testing &amp; Identity Management Made Trivial

## Getting OpenPojo

The latest release is [0.9.1](https://github.com/OpenPojo/openpojo/releases/tag/openpojo-0.9.1). `master` is working
towards 1.0.0; see the [CHANGELOG](CHANGELOG.md) for what changes and how to upgrade.

Maven:
```xml
<dependency>
  <groupId>com.openpojo</groupId>
  <artifactId>openpojo</artifactId>
  <version>0.9.1</version>
  <scope>test</scope>
</dependency>
```

Gradle:
```groovy
testImplementation 'com.openpojo:openpojo:0.9.1'
```

OpenPojo has no required dependencies. Add these to your test classpath when you need them:

| You want | Add |
|---|---|
| Abstract classes validated through a generated subclass | `org.ow2.asm:asm` 9.x (9.0 or later; tested with 9.11.1). Without it, testers on an abstract class fail; leave abstract classes out with `FilterNonConcrete` if you don't want them tested |
| OpenPojo's log output in your logging setup | SLF4J 2.x, or Log4j 2 (`log4j-api`); otherwise it logs through `java.util.logging` |
| Failures reported through your test framework's asserts | TestNG or JUnit 4, found in that order; otherwise a plain `AssertionError` |

## Supported JDKs

OpenPojo is compiled for Java 8 and tested on every pull request on JDK 8, 11, 17, 21, 25 and 27, plus JDK 27 with
reflective final-field writes denied. A weekly job runs the suite on the next early-access JDK.

Records are recognised on JDK 16+ (`PojoClass.isRecord()`) and sealed types on JDK 17+ (`isSealed()`). A record's
accessors count as its getters, and its components are only ever set through the canonical constructor.

## Testing Example
```java
public class PojoTest {
  // Configured for expectation, so we know when a class gets added or removed.
  private static final int EXPECTED_CLASS_COUNT = 1;

  // The package to test
  private static final String POJO_PACKAGE = "com.openpojo.sample";

  @Test
  public void ensureExpectedPojoCount() {
    List <PojoClass> pojoClasses = PojoClassFactory.getPojoClasses(POJO_PACKAGE,
                                                                   new FilterPackageInfo());
    Affirm.affirmEquals("Classes added / removed?", EXPECTED_CLASS_COUNT, pojoClasses.size());
  }

  @Test
  public void testPojoStructureAndBehavior() {
    Validator validator = ValidatorBuilder.create()
                            // Add Rules to validate structure for POJO_PACKAGE
                            // See com.openpojo.validation.rule.impl for more ...
                            .with(new GetterMustExistRule())
                            .with(new SetterMustExistRule())
                            // Add Testers to validate behaviour for POJO_PACKAGE
                            // See com.openpojo.validation.test.impl for more ...
                            .with(new SetterTester())
                            .with(new GetterTester())
                            .build();

    validator.validate(POJO_PACKAGE, new FilterPackageInfo());
  }
}
```

## Identity Management Example
```java
public class Person {
  @BusinessKey(caseSensitive = false)  //Configure your field(s)
  private String lastName;

  @Override
  public boolean equals(Object obj) {
    return BusinessIdentity.areEqual(this, obj);
  }

  @Override
  public int hashCode() {
    return BusinessIdentity.getHashCode(this);
  }

  @Override
  public String toString() {
      return BusinessIdentity.toString(this);
  }
}
```

## Running on newer JDKs

Validating your own classes needs no JVM flags on any supported JDK. Two cases do; both apply to the `master` builds
and the upcoming 1.0.0.

### Fields in JDK internals (`--add-opens`)

Since JDK 16 the JDK refuses reflective access to packages its modules do not open. OpenPojo no longer fails on such a
field: the validator logs a warning and skips it, and reading or writing it throws a `ReflectionException` that names
the flag that would open it, for example:

```
--add-opens java.base/java.time=ALL-UNNAMED
```

You only meet this when you validate JDK types themselves, or classes whose fields are JDK internals (the Kerberos types
in `sun.security.krb5`, for example). Add `NoInaccessibleFieldsRule` to fail such a class instead of skipping its
fields. To open the package for your tests:

```xml
<plugin>
  <artifactId>maven-surefire-plugin</artifactId>
  <configuration>
    <argLine>--add-opens java.base/java.time=ALL-UNNAMED</argLine>
  </configuration>
</plugin>
```

```groovy
test {
  jvmArgs '--add-opens', 'java.base/java.time=ALL-UNNAMED'
}
```

### Writing final fields (`--enable-final-field-mutation`)

JDK 26 ([JEP 500](https://openjdk.org/jeps/500)) warns when code writes a final field through reflection, and a later
JDK will deny it by default. OpenPojo's own testers never write final fields: `GetterTester` and the other testers set
them through the constructor instead. Only your own code calling `PojoField.set` on a final field writes one. OpenPojo
logs a single warning the first time, and if the JDK denies the write, the exception names the flag that allows it:

```
--enable-final-field-mutation=ALL-UNNAMED
```

No JDK allows writing a `static final` field through reflection.

For more examples and the tutorials see the [Wiki](https://github.com/OpenPojo/openpojo/wiki).
