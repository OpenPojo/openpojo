# Validation, inside

```mermaid
sequenceDiagram
  participant T as your test
  participant V as Validator
  participant F as PojoClassFactory
  participant R as rules
  participant X as testers
  T->>V: validate("com.example.shop")
  V->>F: classes in the package
  F-->>V: Customer, Order, …
  loop each class
    V->>R: evaluate(class)
    V->>X: run(class), seeded for this class
  end
  V-->>T: one failure listing every violation, or pass
```

| | Rules | Testers |
|---|---|---|
| Look at | the class's structure | instances, with random values |
| Example | `GetterMustExistRule` | `SetterTester` |
| Write one | implement `Rule` | implement `Tester` |

??? info "Go deeper: why a seed repeats a run"

    Before each tester runs on a class, the random source is reseeded from the validator's seed and the class name. A
    class gets the same values whatever ran before it, on any thread, on the same OpenPojo version and JDK, so the
    seed in a failure reproduces it alone.
    For a run that hangs before it can fail, the validator logs its seed at DEBUG when it starts, under the logger
    `com.openpojo.validation.Validator`.

??? info "Go deeper: what is skipped"

    - Interfaces and enums: rules run, testers don't.
    - Synthetic classes: skipped, with a warning.

    Each skip is logged, and listed with any failure. A run in which nothing else was given fails.

    Fields the JDK won't open (JDK 16+) are not skipped: a warning names each, unless `NoInaccessibleFieldsRule` is
    added, which fails on them. Rules still run; a tester that needs such a field fails on it.
