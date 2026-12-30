# Troubleshooting

Search your message with ++ctrl+k++ / ++cmd+k++. `…` stands for any text.

## Validation

### `is missing a getter` or `is missing a setter`

Add it. Named differently, like `hasItems()`? [Configure the prefixes](reference/cheat-sheet.md#configure-one-validator).
In a class you didn't mean to test, such as a test or a builder?
[Leave it out](tutorial/whole-package.md#a-real-package).

### `Getter returned non equal value for field`

The getter changes or swaps the value. With `on the instance built through the constructor with the most parameters`,
it is right for what the shortest constructor stores and wrong for what the longest does. Not a real getter?
`withAccessorsCheckedByBytecode()`, or `new GetterTester("field")`.

### `are tested with one value each`

A warning, not a failure. The constructor with the most parameters could not be called with random values, so the
getters of the final fields were read on the plain instance alone. The line ends with the reason: a constructor that
checks its arguments needs nothing; a type OpenPojo could not make, or a missing ASM, is named there with its remedy.

A constructor that allocates by an argument really runs out of memory when it is tried. A JVM started with
`-XX:+ExitOnOutOfMemoryError` exits there, and one with `-XX:+HeapDumpOnOutOfMemoryError` writes a dump: leave the
final fields of such a class out with `new GetterTester("field")`.

### `Setter test failed, non equal value for field`

The setter doesn't store its argument: look for a missing `this.` or a copy-paste slip. The message says which other
field changed to the value, if one did. Not a real setter? `withAccessorsCheckedByBytecode()`, or
`new SetterTester("field")`.

### `] threw `

Your code rejected a random value. For the type of a field or of a constructor argument,
[add a generator](tutorial/extending.md#your-types). For the class being validated itself, only `ToStringTester` and
`SerializableTester` use a generator; the other testers call its constructor. For a constructor argument, this message
is the cause of `Failed to create parameters to pass to constructor`.

### `OpenPojo cannot make a […]` and `the JDK does not let it call any of its`

A JDK type OpenPojo can't construct, such as `FileTime`. [Add a generator](guides/newer-jdks.md#a-type-openpojo-cant-make).

### `OpenPojo cannot make a […] with its business keys set`

The type's shortest constructor leaves a required final `@BusinessKey` null, and its constructor with the most
parameters doesn't set it either, or rejects random values. A final field is never written, so
[add a generator](guides/upgrading.md#a-final-business-key-left-null) for the type. When the type is a constructor
argument, this message is the cause of `Failed to create parameters to pass to constructor`.

### `Testers could not run on […]` and `ASM is not on the classpath`

Abstract class: add `org.ow2.asm:asm` 9.x, or filter it out with `FilterNonConcrete`.
The second message alone, from building a validator with `withAccessorsCheckedByBytecode()`: add an ASM 9
[that reads your class files](guides/newer-jdks.md#asm-for-newer-class-files), or build the validator without that
call.

### `Cannot open […] with ASM […]`

With `withAccessorsCheckedByBytecode()`, ASM could not read a class whose accessors it has to read.
`Unsupported class file`: the ASM on the classpath is older than the class file;
[use a newer ASM 9](guides/newer-jdks.md#asm-for-newer-class-files). `No class file found`: the class was made at run
time; validate it without `withAccessorsCheckedByBytecode()`.

### `Package […] is not valid`

No class of that package on the class path. Check the name.

### `No classes to validate`

The package has no class of its own, or the filters keep none. Check the name and the filters; `validateRecursively`
covers sub-packages.

### `No classes were validated`

No rule or tester ran on any class: an empty list, only a `package-info`, or only interfaces and enums with testers
and no rules. The message lists what was skipped. One class at a time? Add `FilterSyntheticClasses`.

### `has classes that cannot be loaded` and `] cannot be loaded: `

A type the class uses is missing at run time; the `NoClassDefFoundError` names it. Put its library on the class path.
`wrong name` or `UnsupportedClassVersionError` instead: the file is not a class of that package, or needs a newer
Java. Not a class this run is about? Validate `PojoClassFactory.getPojoClasses(..)`, which leaves it out with a
warning, or a narrower package.

## equals and hashCode

### `which equals() ignores`

`hashCode` uses a field `equals` doesn't. Use the same fields in both.

### `is not equal to another`

Equal values, unequal objects: a field compared with `==`, or an array in a record.
`==` is found on `String`, `Integer`, `Long`, `Double`, `BigDecimal`, `java.util.Date`, `List`, `Set` and `Map`, among
others; on other types, such as `LocalDate` or `UUID`, it passes.

### `no two instances are equal`

A warning: the constructor gives a field a new value in each instance, such as a random id. `strict()` fails on it;
name the field to leave it out. On an abstract class the cause can be an abstract method `equals` uses, such as
`size()`: `strict()` always fails on that class.

### `is not symmetric`

`a.equals(b) != b.equals(a)` for two instances of the class. A subclass that breaks symmetry with its parent is not
found: the tester compares instances of one class.

### `equal instances have different hashCode() values`

`hashCode` uses something `equals` doesn't, such as an array's identity.

### `does not take part in equals()`

From `strict()`. Add the field to `equals`, or name it in the tester to skip it.

### `could not vary field`

A warning: that field wasn't checked. The message says why. `strict()` fails on it.

### `equals implemented but hashcode isn't` or `hashCode implemented but equals isn't`

Write both, or neither.

## Identity

### `Field required and can't be null`

`equals` or `hashCode` on an object without its `@BusinessKey`. Set it first, or make it `required = false`.

### `Non of the fields in the composite group were populated`

Set at least one key of the composite group.

### `NoClassDefFoundError` from `equals` or `hashCode`

A field of the class, or of a parent, has a type that is missing at run time, so its `@BusinessKey` fields can't be
read. Put that type's library on the class path.

### `No business Keys defined`

Mark the identifying fields with `@BusinessKey`.

### `StackOverflowError` from `equals` or `hashCode`

An object reaches itself through its `@BusinessKey` fields, such as a child whose key is its parent while the parent's
key is its children. Take one side out of the keys. If the objects are only nested very deep, give the thread a larger
stack (`-Xss`): the call then finishes, or shows what the overflow hid, such as a missing key.

### `doesn't declare any 'required' BusinessKeys`

Make one key required, or a composite group.

### `not dispatching 'equals()' calls to BusinessIdentity` or `not dispatching 'hashCode()' calls to BusinessIdentity`

The method doesn't call `BusinessIdentity`. Use that tester only on `@BusinessKey` classes.

## Logs

### `A validator was run while a validator was already running on this thread`

A rule or tester ran a validator of its own. It ran with the seed, generators and prefixes of the outer one. Run it
on its own instead.

### `OpenPojo cannot reach […]` and `the JDK refused to make it accessible`

As a warning: OpenPojo can't reach a field, most often a JDK class's. Rules still run; a tester that reads or writes
it fails.
[Open it, or fail instead](guides/newer-jdks.md#testing-jdk-classes).

As a failure: a tester needs a field of a class whose module doesn't open its package to OpenPojo. Start the test JVM
with the flag the message names.
[Your classes on the module path](guides/newer-jdks.md#your-classes-on-the-module-path).

### `--enable-final-field-mutation`

Your code wrote a final field. [Writing final fields](guides/newer-jdks.md#writing-final-fields).
