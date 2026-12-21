# Troubleshooting

Find the message you got, or search for it with ++ctrl+k++ / ++cmd+k++. Every heading quotes OpenPojo's own words.

## Validation failures

### `is missing a getter` or `is missing a setter`

From `GetterMustExistRule` or `SetterMustExistRule`. Add the accessor. Final fields need no setter, and `static final`
fields need neither.

If the accessor exists under another name, such as `hasItems()` or `withName(..)`, see
[configure one validator](reference/cheat-sheet.md#configure-one-validator).

### `Getter returned non equal value for field`

The getter returned something other than what the field holds: it returns another field, or changes the value. With
`built through argument [n] of constructor`, the field was filled through the constructor, and the getter doesn't
return what the constructor stored.

- Make the getter return the field. To round or trim, do it where the value is stored.
- The method isn't that field's getter, as a `size()` returning `items.size()` next to a field `size`: build the
  validator with `withAccessorsCheckedByBytecode()`, or leave the field out with `new GetterTester("size")`.

### `Setter test failed, non equal value for field`

The setter doesn't store what it's given. Look for `name = name` without `this.`, or a setter copied from another one:
[step 2 of the tutorial](tutorial/reading-failures.md) shows one. A method that isn't the field's setter: as above, with
`new SetterTester("name")`.

### `] threw `

Your constructor or method refused a random value, as a constructor that validates its argument does. Teach OpenPojo to
make that type with a [random generator](tutorial/random-values.md), or leave the field out of the tester.

### `OpenPojo cannot make a […]` and `the JDK does not let it call any of its`

A field or constructor argument has a JDK type OpenPojo can't construct, such as `FileTime`, from JDK 16. Register a
generator for the type, or pass the `--add-opens` flag the message names.
[Running on newer JDKs](guides/newer-jdks.md#a-type-openpojo-cant-make) lists them.

### `Testers could not run on […]` and `ASM is not on the classpath`

Testing an abstract class, or a field of an abstract type, needs `org.ow2.asm:asm` 9.x on the test classpath. Add it,
or leave abstract classes out with `FilterNonConcrete`.

## equals and hashCode

### `which equals() ignores`

`hashCode` uses a field that `equals` doesn't compare, so two equal objects can hash differently. Add the field to
`equals`, or remove it from `hashCode`. If the field caches the hash code, name it:
`new EqualsAndHashCodeTester("cachedHash")`.

### `is not equal to another`

Two objects built from equal values aren't equal. `equals` compares a field with `==`, compares an array in a record,
or the constructor gives each object something new, such as a random UUID. Compare with `equals`, or name the field in
the tester's constructor.

### `is not symmetric`

`a.equals(b)` and `b.equals(a)` disagree, usually from an `instanceof` check in a class hierarchy. Compare
`getClass()` instead.

### `equal instances have different hashCode() values`

`hashCode` uses something `equals` doesn't, such as identity or an array's own `hashCode`. Use the same fields in both.

### `does not take part in equals()`

From `strict()`: a field `equals` ignores. Add it to `equals`, or name it in the tester's constructor if leaving it out
is intended.

### `could not vary field`

A warning: the tester couldn't make an instance that differs in that field, so it didn't check whether `equals` uses it.
The message says why. `strict()` fails on it.

### `equals implemented but hashcode isn't` or `hashCode implemented but equals isn't`

From `EqualsAndHashCodeMatchRule`. Write both, or neither.

## Identity

### `Field required and can't be null`

A `BusinessException` from your own code: `equals` or `hashCode` ran on an object whose `@BusinessKey` field is null.
Set the key before comparing or hashing, or make it `@BusinessKey(required = false)`.

### `Non of the fields in the composite group were populated`

As above, for a group of `@BusinessKey(composite = true)` fields: at least one of them needs a value.

### `No business Keys defined`

`BusinessIdentity` was called on a class with no `@BusinessKey` field. Mark the fields that identify it.

### `doesn't declare any 'required' BusinessKeys`

From `BusinessKeyMustExistRule`: every key is optional. Make one required, or a composite group.

### `not dispatching 'equals()' calls to BusinessIdentity` or `not dispatching 'hashCode()' calls to BusinessIdentity`

From `BusinessIdentityTester`: the method doesn't call `BusinessIdentity`. Add the tester only to classes that use
`@BusinessKey`.

## Warnings and other messages

### `Random values come from seed`

Not an error: the seed of this run, logged once. Pass the flag it shows to get the same random values again.

### `OpenPojo cannot reach […]` and `the JDK refused to make it accessible`

A warning, when you validate a JDK class itself on JDK 16 or later: the field is skipped. See
[testing JDK classes](guides/newer-jdks.md#testing-jdk-classes).

### `--enable-final-field-mutation`

Your own code wrote a final field through `PojoField.set`. See [writing final fields](guides/newer-jdks.md#writing-final-fields).

### `Package […] is not valid`

No class of that package is on the class path: check the name for a typo.
