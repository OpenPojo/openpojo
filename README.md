# OpenPojo [![CI](https://github.com/OpenPojo/openpojo/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/OpenPojo/openpojo/actions/workflows/ci.yml) [![Coverage Status](https://coveralls.io/repos/github/OpenPojo/openpojo/badge.svg?branch=master)](https://coveralls.io/github/OpenPojo/openpojo?branch=master) [![Mutation score](https://img.shields.io/endpoint?style=flat&url=https%3A%2F%2Fbadge-api.stryker-mutator.io%2Fgithub.com%2FOpenPojo%2Fopenpojo%2Fmaster)](https://dashboard.stryker-mutator.io/reports/github.com/OpenPojo/openpojo/master) [![Maven Central](https://img.shields.io/maven-central/v/com.openpojo/openpojo)](https://central.sonatype.com/artifact/com.openpojo/openpojo)
POJO Testing &amp; Identity Management Made Trivial

One test checks every POJO in a package: that its fields have getters and setters, that these work, and that `equals`
and `hashCode` agree. A class or a field you add later is tested too, without touching the test. OpenPojo can also give
a class its `equals` and `hashCode`, from the fields you mark with
[`@BusinessKey`](https://openpojo.com/stable/tutorial/identity/), and a `toString` that prints every field.

It runs on Java 8 to 27, with any test framework, and needs no other library, except in the cases below.

**The documentation is at [openpojo.com](https://openpojo.com).** Start with the
[tutorial](https://openpojo.com/stable/tutorial/): six steps, 18 minutes.

## Getting OpenPojo

Maven:
```xml
<dependency>
  <groupId>com.openpojo</groupId>
  <artifactId>openpojo</artifactId>
  <version>1.0.0</version>
  <scope>test</scope>
</dependency>
```

Gradle:
```groovy
testImplementation 'com.openpojo:openpojo:1.0.0'
```

If your own code uses `@BusinessKey`, drop the `test` scope, or use `implementation` in Gradle.

To test abstract classes, or classes that hold or take one OpenPojo has no generator for, add `org.ow2.asm:asm` 9.x to
the test classpath. `ValidatorBuilder.withAccessorsCheckedByBytecode()` needs it too, in a version
[as new as your class files](https://openpojo.com/stable/guides/newer-jdks/#asm-for-newer-class-files).

OpenPojo logs through SLF4J 2.x, Log4j 2 or `java.util.logging`, the first it finds. A Java runtime cut down to
`java.base` needs one of them added; the last is the module `java.logging`.

## Example

```java
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Test;

public class PojoTest {
  @Test
  public void everyPojoIsWellFormed() {
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester(), new EqualsAndHashCodeTester())
        .build();

    validator.validate("com.example.shop", new FilterPackageInfo()); // your package
  }
}
```

Add a field and forget its setter, and this test fails. It is a JUnit 4 test; in a JUnit 5 build, import
`org.junit.jupiter.api.Test` instead. The [cheat sheet](https://openpojo.com/stable/reference/cheat-sheet/) has more.

## What is new in 1.0.0

OpenPojo works on JDK 8 to 27, where 0.9.1 broke on JDK 16 and later, and knows records and sealed types. A run lists
every violation in one report instead of stopping at the first, and a failure names the seed that repeats its random
values. `EqualsAndHashCodeTester` tests the `equals` and `hashCode` a class already has, and `NoInaccessibleFieldsRule`
fails a class with a field the JDK does not let OpenPojo reach. 1.0.0 also finds mistakes that 0.9.1 passed, so a test
that was green can fail: the [upgrade guide](https://openpojo.com/stable/guides/upgrading/) goes by the message you see,
and the [changelog](CHANGELOG.md#100-2026-12-30) lists every change.

## Verifying a download

Every jar and POM OpenPojo publishes to Maven Central has a PGP signature beside it: the same name with `.asc`
added. Releases from 1.0.0 on are signed with this key:

```text
pub   rsa4096 2026-12-07
      7B09 0EEC 4DE8 5535 638A  14CF 4990 9E3C 45BD CE8D
uid   Osman Shoukry <oshoukry@openpojo.com>
```

0.8.11 to 0.9.1 were signed with another key, `23D1 81EA 25F5 0820 10AC  D475 874E 8DCF CBE9 B32B`.

To check a jar, fetch the key by its fingerprint and verify the signature:

```bash
V=1.0.0
curl -fsSO https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar
curl -fsSO https://repo1.maven.org/maven2/com/openpojo/openpojo/$V/openpojo-$V.jar.asc
gpg --keyserver hkps://keyserver.ubuntu.com --recv-keys 7B090EEC4DE85535638A14CF49909E3C45BDCE8D
gpg --verify openpojo-$V.jar.asc openpojo-$V.jar
```

`gpg` answers `Good signature from "Osman Shoukry <oshoukry@openpojo.com>"` and prints the fingerprint above. It also
warns that the key is not certified with a trusted signature: that only says you have not signed the key yourself.

## More

- [Rules, testers and filters](https://openpojo.com/stable/reference/rules-and-testers/): what each one checks
- [Troubleshooting](https://openpojo.com/stable/troubleshooting/): find your message
- [Compatibility](https://openpojo.com/stable/reference/compatibility/): what 1.x promises
- [CONTRIBUTING.md](CONTRIBUTING.md): build OpenPojo or send a change
