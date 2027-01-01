---
hide:
  - toc
---

# Rules, testers and filters

Everything OpenPojo ships, grouped by what it checks.

<div class="op-kinds">
<p class="op-kind op-kind--rule"><strong>Rule</strong> reads how a class is written. Never runs it.</p>
<p class="op-kind op-kind--tester"><strong>Tester</strong> builds instances and calls their methods.</p>
<p class="op-kind op-kind--filter"><strong>Filter</strong> chooses which classes get checked.</p>
</div>

Add a rule or a tester with `ValidatorBuilder.create().with(new GetterTester())`:
[first test](../tutorial/first-test.md).

Topics:
[Getters and setters](#getters-and-setters) ·
[`equals` and `hashCode`](#equals-and-hashcode) ·
[Business identity](#business-identity) ·
[Fields](#fields) ·
[Serialization](#serialization) ·
[Class shape](#class-shape) ·
[Filters](#filters)

## Getters and setters

<div class="op-specs" markdown>

<div class="op-spec op-spec--rule" markdown>
### `GetterMustExistRule`
Every field has a getter.

- **Fails** a field with no getter.
- **Leaves alone** `static final` constants.
</div>

<div class="op-spec op-spec--rule" markdown>
### `SetterMustExistRule`
Every field that can change has a setter.

- **Fails** a non-final field with no setter.
- **Leaves alone** final fields.
</div>

<div class="op-spec op-spec--tester" markdown>
### `GetterTester`
Each getter returns its field's value.

- **How** puts a random value in the field, then calls the getter; then again with a value that differs. A final
  field is never written: its getter is read on two instances, built through the shortest and the longest
  constructor, or on the first alone, with a warning, when the longest refuses random values.
- **Leaves alone** fields with no getter.
- **Not checked** the getters of a class whose only constructor takes its builder, when a new builder holds
  nothing: the final fields stay unset, so getters that return each other's field pass. A
  [generator](../tutorial/extending.md#your-types) that fills the builder makes them fail.
- **Option** `new GetterTester("cachedHash")` skips the fields you name.
</div>

<div class="op-spec op-spec--tester" markdown>
### `SetterTester`
Each setter stores the value it's given.

- **How** calls the setter with a random value, then reads the field; then again with a value that differs. A
  second value the setter refuses, by throwing or by keeping the first, is tried once more on a new instance, so a
  setter that may be called once passes, unless its field is static: a new instance shares it.
- **Also** a fluent setter that returns `this` passes. A wither, which returns another instance of its class without
  setting the value on its own instance, is checked on the instance it returns: that one must hold the value, and its
  own instance must keep the value it had. No other field of either is compared. A method that sets the value on its own
  instance is tested as a setter, whatever it returns. An abstract class has no withers: each of its setters is checked
  on the instance it was called on, so a wither there fails.
- **Leaves alone** fields with no setter.
- **Not checked** whether the setter also changed another field. A setter that adds to a set or a map, where it
  should replace, can pass when the set's elements or the map's keys have few values, as an enum's.
- **Option** `new SetterTester("cachedHash")` skips the fields you name.
</div>

</div>

A getter is `getName()`, `isActive()` or a record-style `name()`. Add your own prefixes with
`withGetterPrefix("has")` and `withSetterPrefix("with")` on `ValidatorBuilder`.

Both testers:

- compare with `equals()`, so an accessor that copies its value passes; a value whose `equals` is
  `BusinessIdentity`'s must be the same instance;
- test the fields the class declares, static ones too, and none it inherits; a static field is left holding the
  last random value;
- never try `null`, so an accessor that is wrong only for `null` passes; the exception is a final field its
  constructor left null, which its getter is read on;
- stop at the first accessor of a class that throws: the fields after it are tested once it is fixed;
- pass over a field whose getter returns anything but the field's type or a supertype of it, as `int getCount()`
  for an `Integer count`, or whose setter takes another type than the field's: only `GetterMustExistRule` and
  `SetterMustExistRule` fail it, as missing;
- with `withAccessorsCheckedByBytecode()`, pass over an accessor that uses another field by mistake, as a
  `getStreet()` that returns `city`: keep both rules on, which report it as missing.

## Equals and hashCode { #equals-and-hashcode }

<div class="op-specs" markdown>

<div class="op-spec op-spec--rule" markdown>
### `EqualsAndHashCodeMatchRule`
`equals` and `hashCode` come as a pair.

- **Fails** a class that declares one without the other.
</div>

<div class="op-spec op-spec--tester" markdown>
### `EqualsAndHashCodeTester`
`equals` and `hashCode` keep their contract.

- **How** builds an instance, an equal copy, and one instance per field that differs in that field only.
  Inherited fields count. A final field is changed through its constructor argument, never written.
- **Fails** copies that aren't equal or hash differently, a field that changes `hashCode` but not `equals`, and a
  field OpenPojo can't reach.
- **Leaves alone** classes that don't override `equals`.
- **Not checked** a field that is `null`, in `equals` or in `hashCode`; `==` on types such as `LocalDate` or
  `UUID`; values that differ only in the sign of zero, a `BigDecimal`'s scale or letter case; a subclass against its
  parent; and two changed instances against each other, so an `equals` that is not transitive passes.
- **Option** `.strict()` also fails a field left out of `equals`. Named fields are exempt:
  `new EqualsAndHashCodeTester("id").strict()`.
</div>

</div>

[Tutorial: equals and hashCode](../tutorial/equals-and-hashcode.md)

## Business identity

For classes whose `equals`, `hashCode` and `toString` hand off to OpenPojo's `BusinessIdentity`, driven by
`@BusinessKey` fields.

<div class="op-specs" markdown>

<div class="op-spec op-spec--rule" markdown>
### `BusinessKeyMustExistRule`
The class has a business key.

- **Fails** a class with no `@BusinessKey` field that is `required` or `composite`, counting its superclasses.
</div>

<div class="op-spec op-spec--tester" markdown>
### `BusinessIdentityTester`
`equals` and `hashCode` call `BusinessIdentity`.

- **How** swaps in a stand-in identity and checks both methods return what it says.
- **Note** not thread safe: don't run it in parallel with other identity tests.
</div>

<div class="op-spec op-spec--tester" markdown>
### `ToStringTester`
`toString` calls `BusinessIdentity`.

- **Also** a record passes with its own form, `Point[x=1, y=2]`, naming every component.
</div>

</div>

[Tutorial: identity](../tutorial/identity.md)

## Fields

<div class="op-specs" markdown>

<div class="op-spec op-spec--rule" markdown>
### `NoPublicFieldsRule`
No field is public.

- **Fails** any public field, constants included.
</div>

<div class="op-spec op-spec--rule" markdown>
### `NoPublicFieldsExceptStaticFinalRule`
Only constants are public.

- **Fails** a public field that isn't `static final`.
</div>

<div class="op-spec op-spec--rule" markdown>
### `NoStaticExceptFinalRule`
No shared mutable state.

- **Fails** a static field that isn't final.
</div>

<div class="op-spec op-spec--rule" markdown>
### `NoPrimitivesRule`
Fields use wrapper types, so "not set" differs from `0`.

- **Fails** an `int`, `boolean` or other primitive field. Use `Integer`, `Boolean`.
- **Leaves alone** `static final` constants.
</div>

<div class="op-spec op-spec--rule" markdown>
### `NoFieldShadowingRule`
No field hides one in a superclass.

- **Fails** a field with the same name as a superclass field.
- **Leaves alone** `serialVersionUID`, and a static field with the name of a static superclass field, such as a
  logger each class declares.
- **Option** `new NoFieldShadowingRule("id")` allows the names you give.
</div>

<div class="op-spec op-spec--rule" markdown>
### `NoInaccessibleFieldsRule`
Every field can be checked.

- **Fails** a field OpenPojo can't reach, from JDK 16 on, instead of a warning.
- **Why** so a field out of reach fails the run, also when no tester needs it.
  [Newer JDKs](../guides/newer-jdks.md)
</div>

<div class="op-spec op-spec--tester" markdown>
### `DefaultValuesNullTester`
A new instance starts with null fields.

- **Fails** a field the constructor or an initializer sets, static fields too. A class with no no-argument
  constructor is built with random arguments, so every field its constructor stores an argument in fails: leave
  such a class out.
- **Leaves alone** final, primitive and `@BusinessKey` fields, and the fields a class inherits.
- **Note** `GetterTester` and `SetterTester` leave a static field that has accessors holding a random value, so it
  fails here once either has run on the class in the same JVM. Name the field in both,
  `new GetterTester("field")`, to keep it null.
</div>

</div>

## Serialization

<div class="op-specs" markdown>

<div class="op-spec op-spec--rule" markdown>
### `SerializableMustHaveSerialVersionUIDRule`
A `Serializable` class declares its version.

- **Fails** a missing `serialVersionUID`, or one that isn't `static final long` or is spelled in a different case.
- **Leaves alone** classes that aren't `Serializable`, and interfaces. Also enums and records: Java doesn't check the
  field for them.
</div>

<div class="op-spec op-spec--tester" markdown>
### `SerializableTester`
An instance can be written and read back.

- **How** fills every field with a random value, then writes and reads the instance.
- **Leaves alone** classes that aren't `Serializable`, with a warning.
- **Not checked** that what is read back equals what was written.
- **Option** `new SerializableTester(true)` also fails a non-transient field whose type is an interface that
  doesn't extend `Serializable`.
</div>

</div>

## Class shape

<div class="op-specs" markdown>

<div class="op-spec op-spec--rule" markdown>
### `NoNestedClassRule`
Each class lives in its own file.

- **Fails** a nested class.
</div>

<div class="op-spec op-spec--rule" markdown>
### `TestClassMustBeProperlyNamedRule`
Test classes are named so build tools find them.

- **Fails** a class with JUnit 4, JUnit 5 or TestNG `@Test`s, its own or inherited, that isn't named
  `Test…`, `…Test` or `…TestCase`.
- **Leaves alone** abstract classes.
- **Option** a constructor takes your own prefixes, suffixes and annotations.
</div>

</div>

## Filters

Pass filters after the package. A class is checked only when every filter keeps it:
`validator.validate("com.example.shop", new FilterPackageInfo(), new FilterEnum())`. A filter is a
`PojoClassFilter`, so a lambda works too: `pojoClass -> !pojoClass.getName().endsWith("Test")`.

<div class="op-specs" markdown>

<div class="op-spec op-spec--filter" markdown>
### `FilterPackageInfo`
Leaves out `package-info`. Use it almost always.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterNonConcrete`
Leaves out interfaces, enums and abstract classes.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterEnum`
Leaves out enums.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterNestedClasses`
Leaves out nested classes.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterSyntheticClasses`
Leaves out classes the compiler generated.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterCloverClasses`
Leaves out classes Clover's coverage tool generated.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterClassName`
Keeps classes whose full name matches a regular expression: `new FilterClassName("Dto$")`.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterBasedOnInheritance`
Keeps classes that extend or implement a type, but not the type itself:
`new FilterBasedOnInheritance(Entity.class)`.
</div>

<div class="op-spec op-spec--filter" markdown>
### `FilterChain`
Bundles filters into one: keeps a class only when all of them do.
</div>

</div>
