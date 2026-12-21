# OpenPojo

Test every POJO in a package with one short test, and give your classes an `equals` and `hashCode` you don't have to
write.

```java
--8<-- "GettingStartedTest.java:test"
```

Add a class to the package, or a field to a class, and this test covers it. Nothing to update.

[Get started](getting-started.md){ .md-button .md-button--primary }

## What do you want to do?

| I want to | Page |
|---|---|
| Test getters and setters | [Getting started](getting-started.md) |
| Test the `equals` and `hashCode` I have, from an IDE, Lombok or a record | [equals and hashCode](equals-and-hashcode.md) |
| Stop writing `equals` and `hashCode` | [Identity](identity.md) |
| Fix a message about `--add-opens` or final fields | [Running on newer JDKs](newer-jdks.md) |
| Move from 0.9.1 to 1.0 | [Upgrading](upgrading.md) |

## How it fits together

```mermaid
flowchart LR
  subgraph tests [In your tests]
    V[Validator] --> R["Rules<br/>is it built right?"]
    V --> T["Testers<br/>does it work?"]
  end
  subgraph code [In your code]
    K["@BusinessKey fields"] --> B[BusinessIdentity]
  end
  R --> P[Your classes]
  T --> P
  B --> P
```

The two halves are independent: use either, or both.

OpenPojo runs on Java 8 and later, and is tested on JDK 8, 11, 17, 21, 25 and 27.
