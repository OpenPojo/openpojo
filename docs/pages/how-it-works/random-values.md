# Random values, inside

Every field and constructor argument needs a value. `RandomFactory` finds one:

```mermaid
flowchart LR
  N["type T"] --> A["1 · the validator's<br/>own generators"] --> B["2 · registered generators<br/><small>built-in, addRandomGenerator</small>"] --> K["3 · built from<br/>its shape"]
  classDef y fill:#ffe598,stroke:#0b2545,color:#0b2545
  class A,B,K y
```

First match wins. For a `List<String>` or `Map<String, Integer>` field, a generator of yours for `List` or `Map` is
asked only when it implements `ParameterizableRandomGenerator`.

By shape:

| T is | Value |
|---|---|
| an interface | a proxy whose methods return random values |
| an enum | one of its constants |
| an array | random elements |
| sealed | one of its permitted subclasses |
| a class | its fewest-argument constructor that does not take the class itself, called with random arguments, made the same way |

Built in: primitives, strings, numbers, dates and `java.time`, collections, maps, and more.

??? info "Go deeper: generic types"

    A generator you register for `List` or `Map` is also used for a field such as `List<String>` or
    `Map<String, Integer>`, and the latest registration for a type wins. A plain generator cannot see the
    type arguments, so OpenPojo logs a warning when it uses one for such a field. Implement
    `ParameterizableRandomGenerator` instead if your generator needs the type arguments.

??? info "Go deeper: repeatable randomness"

    Every value comes from `RandomSource.getRandom()`. Each validator has a seed of its own, printed with every
    failure. Draw from it in your own generators and the seed repeats them too.

??? info "Go deeper: which constructor"

    Constructors that do not take the class itself come first, fewest arguments first; of several with the same
    number, the first by the names `Class.getName()` gives their parameter types. Those that take the class itself
    or an array of it, such as a copy constructor, come after them. The first that can be called is used, and no
    other is tried when it throws.

??? info "Go deeper: abstract classes"

    An abstract class has no constructor to call, so OpenPojo generates a subclass with ASM. Add `org.ow2.asm:asm` 9.x
    to the test classpath.

??? info "Go deeper: cycles"

    A type that needs itself, such as a node holding a node, gets `null` the second time round.
