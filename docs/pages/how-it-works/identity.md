# Identity, inside

```mermaid
sequenceDiagram
  participant C as your class
  participant B as BusinessIdentity
  participant F as IdentityFactory
  participant H as IdentityHandler
  C->>B: areEqual(this, other)
  B->>F: handler for this object
  F-->>B: yours if registered, else the default
  B->>H: validate both: required keys set?
  B->>H: areEqual: compare @BusinessKey fields
  H-->>C: true / false
```

`hashCode` and `toString` take the same path.

??? info "Go deeper: your own handler"

    Implement `IdentityHandler` and register it with `IdentityFactory.registerIdentityHandler`. Handlers registered
    later are asked first; the default answers for everything else.

??? info "Go deeper: speed"

    The keys of each class are found once and cached. `equals` and `hashCode` then read only those fields.
