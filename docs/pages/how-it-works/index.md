# How it works

Four parts. Your tests use three. Your production code may use the fourth.

```mermaid
flowchart LR
  subgraph tests ["In your tests"]
    T["your test"] --> V["ValidatorBuilder<br/>rules + testers"]
    V --> RF["RandomFactory<br/>makes values"]
  end
  subgraph prod ["In your code"]
    E["equals / hashCode"] --> B["BusinessIdentity"]
  end
  V --> P["PojoClassFactory<br/>reads classes"]
  RF --> P
  B --> P
  classDef core fill:#caccff,stroke:#0b2545,color:#0b2545
  classDef val fill:#73ffa5,stroke:#0b2545,color:#0b2545
  classDef rnd fill:#ffe598,stroke:#0b2545,color:#0b2545
  classDef id fill:#fca8e6,stroke:#0b2545,color:#0b2545
  class P core
  class V val
  class RF rnd
  class B id
```

<div class="op-cards">
<a class="op-card op-card--mint" href="validation/"><strong>Validation</strong><span>Rules read. Testers run. One report.</span></a>
<a class="op-card op-card--yellow" href="random-values/"><strong>Random values</strong><span>How it makes any object, repeatably.</span></a>
<a class="op-card op-card--lavender" href="reflection/"><strong>Reflection</strong><span>Fields, accessors, constructors.</span></a>
<a class="op-card op-card--pink" href="identity/"><strong>Identity</strong><span>equals and hashCode from annotations.</span></a>
</div>
