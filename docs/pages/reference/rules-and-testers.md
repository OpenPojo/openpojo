# Rules, testers and filters

Everything OpenPojo ships, one line each. **Rules** check how a class is built; **testers** make instances and use them;
**filters** choose the classes a validator sees.

## Rules

| Rule | Fails a class when |
|---|---|
| `GetterMustExistRule` | a field has no getter, except `static final` fields |
| `SetterMustExistRule` | a field has no setter, except final fields |
| `BusinessKeyMustExistRule` | no `@BusinessKey` must have a value (required, or a composite group) |
| `EqualsAndHashCodeMatchRule` | it overrides one of `equals` and `hashCode` but not the other |
| `NoInaccessibleFieldsRule` | OpenPojo can't reach a field, from JDK 16, instead of skipping it |
| `NoFieldShadowingRule` | a field has the name of one in a superclass |
| `NoNestedClassRule` | it is a nested class |
| `NoPrimitivesRule` | a field has a primitive type, such as `int` |
| `NoPublicFieldsRule` | a field is public |
| `NoPublicFieldsExceptStaticFinalRule` | a field is public, except `static final` constants |
| `NoStaticExceptFinalRule` | a static field isn't final |
| `SerializableMustHaveSerialVersionUIDRule` | it is `Serializable` without a `serialVersionUID` |
| `TestClassMustBeProperlyNamedRule` | a class with `@Test` methods isn't named `Test…`, `…Test` or `…TestCase` |

## Testers

| Tester | Checks that |
|---|---|
| `GetterTester` | each getter returns the field's value |
| `SetterTester` | each setter stores the value it's given; a wither returns a copy holding it |
| `EqualsAndHashCodeTester` | `equals` and `hashCode` keep their contract; `strict()` also asks every field to take part |
| `BusinessIdentityTester` | `equals` and `hashCode` call `BusinessIdentity` |
| `ToStringTester` | `toString` calls `BusinessIdentity`, or has a record's form |
| `SerializableTester` | an instance survives serialization and back |
| `DefaultValuesNullTester` | fields start out null, except final and primitive ones |

`GetterTester`, `SetterTester` and `EqualsAndHashCodeTester` take the names of fields to leave out:
`new GetterTester("cachedHash")`.

## Filters

A filter is a `PojoClassFilter`, so a lambda works too: `pojoClass -> !pojoClass.getName().endsWith("Test")`.

| Filter | Leaves out |
|---|---|
| `FilterPackageInfo` | `package-info` |
| `FilterNonConcrete` | interfaces, enums and abstract classes |
| `FilterEnum` | enums |
| `FilterNestedClasses` | nested classes |
| `FilterSyntheticClasses` | classes the compiler generated |
| `FilterCloverClasses` | classes Clover's coverage instrumentation generated |
| `FilterClassName` | classes whose name doesn't match a regular expression |
| `FilterBasedOnInheritance` | classes that don't extend or implement a type, and the type itself |
| `FilterChain` | what any of its filters leaves out |
