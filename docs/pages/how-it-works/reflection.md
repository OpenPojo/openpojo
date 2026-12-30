# Reflection, inside

Everything else works on this model of your class:

```mermaid
flowchart LR
  F["PojoClassFactory"] -- getPojoClass --> C["PojoClass"]
  C --> FL["PojoField<br/><small>each field, inherited too</small>"]
  C --> M["PojoMethod<br/><small>constructors, methods</small>"]
  FL -- "getter, setter" --> M
  classDef l fill:#caccff,stroke:#0b2545,color:#0b2545
  class F,C,FL,M l
```

How a field finds its accessors:

```mermaid
flowchart LR
  F["field name"] --> G["getName() / isName()"]
  F --> R["name() — record style"]
  F --> P["your prefixes<br/><small>withFieldPrefix, withGetterPrefix</small>"]
```

??? info "Go deeper: methods that only look like accessors"

    A `size()` returning `items.size()` isn't the getter of a field `size`.
    `ValidatorBuilder.withAccessorsCheckedByBytecode()` reads the method's bytecode before trusting the name.

??? info "Go deeper: which constructor"

    `InstanceFactory` uses the constructor with the fewest arguments that does not take the class itself to make a
    plain instance, and the one with the most for a second instance to read the getters of final fields on. Of several
    with the fewest, it is the same one on every run: [Random values, inside](random-values.md) says which.
