# Changelog

All notable changes to OpenPojo. Versions before 1.0.0 are listed on the
[GitHub releases page](https://github.com/OpenPojo/openpojo/releases).

## Unreleased (1.1.0)

### Behaviour changes

- **Package scans return classes in name order** (#341). `PojoClassFactory.getPojoClasses` and
  `getPojoClassesRecursively` now sort the classes they return by name, and sub-packages by package name, instead of
  returning them in the order of a hash set. That order depended on the JDK version and on JVM flags, so the class a
  `stopAtFirstViolation()` run named first could differ between CI and a developer's machine, and a full report listed
  its classes in a different order on every JVM. The order is now `Ant Bee Cat Dog Eel Fox` for any package, on every
  JVM.

## 1.0.0 (2026-12-30)

1.0.0 keeps OpenPojo working on JDK 16 and later, where strong encapsulation and the coming final-field restrictions
([JEP 500](https://openjdk.org/jeps/500)) broke 0.9.1. It is compiled for Java 8, and every pull request is tested on
JDK 8, 11, 17, 21, 25 and 27, and on Windows with JDK 21. What 1.x promises from here on is in the
[compatibility statement](https://openpojo.com/1.0/reference/compatibility/).

### Behaviour changes

- **Final fields are set through the constructor, never by reflection** (#153, #154). `GetterTester` reads the getter
  of a final field on two instances, the one the shortest constructor makes and the one the constructor with the most
  parameters makes from random values, and checks it against the field's value on each, so a constructor may
  normalise its argument, as min, max or a clamp do (#193, #425). A getter that returns the wrong field now fails, even
  when the no-argument constructor leaves every field null; 0.9.1, which read it on the first instance alone, passed
  it. When the constructor with the most parameters cannot be called with random values, as one that checks its
  arguments or allocates by one of them, the getters are read on the first instance alone, as in 0.9.1, and a warning
  is logged; the class does not fail for it.
  `InstanceFactory` no longer randomizes final `@BusinessKey` fields after construction, and `SerializableTester` skips
  null final fields instead of filling them. A random value of a class whose shortest constructor leaves null a final
  `@BusinessKey` it declares and `BusinessIdentity` requires, a required key or every key of a composite group, is
  made through its constructor with the most parameters instead, so a class that holds such a type in a `Set` or as a
  `Map` key passes as it did (#426). When that constructor leaves the key null as well, or cannot be called with
  random values, running out of memory for a size it allocates by included, no value is made and the run fails with
  `OpenPojo cannot make a [...] with its business keys set`, which says to write a generator for the type; 0.9.1
  passed such a class by writing the key. The failure meets a tester that asks for a random value of the type: on a
  class that holds it in a field, in a `List` or as a plain field as well, and `ToStringTester` and
  `SerializableTester` on the type itself; 0.9.1 passed these too. Where a tester takes a constructor that refuses
  for a warning, as `GetterTester` does for its second instance, it stays a warning. A final key whose type is
  already being made, which `RandomFactory` leaves null to end the cycle, is not counted: such a value is kept as it
  is.
- **`GetterTester` and `SetterTester` test each accessor with two values that differ** (#293). One random value
  matched a wrong accessor whenever it happened to be the value already there: for a `boolean`, a `Boolean` or an enum
  with two constants, on about half of all runs, in 0.9.1 too. A setter that stores nothing or a value of its own, a
  getter that returns a value of its own or another field's, and a wither that ignores its argument passed by chance.
  Now each setter is called with two values, and each getter is read with two. **A class that passed by chance fails
  on every run**; fix the accessor, or leave the field out with `new GetterTester("field")` or
  `new SetterTester("field")`. The second value is drawn again, up to 20 times, until it differs from the first; a type
  no second value can be made of, as an enum with one constant, is tested with one value as before. A final field's two
  values are what its two instances hold (see above) and are not drawn again, so a wrong getter of a final field with
  few values, as a `boolean`, a `Boolean` or an enum with two constants, can still pass by chance, as in 0.9.1 (#425).
  A setter and a getter are called twice per field, on the same instance, and the testers log two `Testing Field`
  lines for it. So a getter that caches something made from its field fails as well: leave such a field out by name.
  A setter is given the value its field holds first, when that is one of the two, and then the other; a second value
  it refuses there, by throwing or by keeping the first, it is given once more on a new instance, with log lines of
  its own (#427). So a setter that only switches a flag one way, as `if (deleted) this.deleted = true`, or
  that may be called once, passes on every run as in 0.9.1, and one that flips its field fails on every run. One
  that adds to its field, which 0.9.1 passed, fails too, unless the type has few values, as a set of an enum's
  constants or a map with such keys: there it can still pass, for a `Set` of an enum with two constants on about nine
  runs in ten, and for an `EnumSet`, which is always made with every constant, on every run. A setter that throws from
  its second call on for any other reason passes as well, and nothing says what it threw. A static field is shared with
  the new instance, so a static field's setter that may be called once fails, where 0.9.1 passed it when nothing had
  written the field yet, and one that only switches a flag one way fails once the flag is switched, as `GetterTester`
  or an earlier run in the same JVM can leave it. A wither's copy is checked for both values, also for the one its own
  instance holds. A failure on the second value says "the second value tested on the same instance".
- **A run that validates no class fails** (#295). A run that checked nothing passed, in 0.9.1 too. Now it fails with
  an `AssertionError`:
  - `Validator.validate(packageName, filters)` and `validateRecursively`, when the package and the filters select no
    class, as happens with a package that holds only sub-packages, a name with a trailing dot, an empty name where
    no class is in the unnamed package, or a filter that keeps nothing. The message names the package and the number
    of filters applied, such as `No classes to validate in package [com.example] with 2 filters.`
  - Any run, `ValidationHelper.runValidation` included, in which no rule was evaluated and no tester ran on any class:
    an empty list, only synthetic classes such as a package's `package-info`, or only interfaces and enums when the
    validator has testers and no rules. The message is `No classes were validated.`, followed by what was skipped.

  **A test that passed while validating nothing fails**: correct the package name or the filters, use
  `validateRecursively` to reach sub-packages, and keep interfaces and enums out of a run that has only testers, as
  `FilterNonConcrete` does.
  **A loop that validates one class at a time fails on each class that is skipped**, where the same classes pass
  as one list or one package run: a `package-info`, a class the compiler makes, such as `Order$1` for a `switch` on an
  enum, and with testers only an interface or an enum. Leave the first two out with `FilterSyntheticClasses`. A class
  count kept by hand is no longer needed to catch a run that validates nothing.
- **A class that cannot be loaded fails a validation run over its package** (#294). A class that names a type missing
  at run time, as its superclass or as the type of a field, a method or a constructor argument, was left out without
  failing anything, in 0.9.1 too. A package scan dropped it, with a warning at most, so `validate("com.example")`
  passed without it. `PojoClassFactory.getPojoClass(Class)` returned null, and validating that ended in a
  `NullPointerException`.
  Now `Validator.validate(String, ..)` and `validateRecursively` read every class first and then fail with one
  `ReflectionException` that names each class that cannot be loaded and why, as
  `Class [com.example.Invoice] cannot be loaded: java.lang.NoClassDefFoundError: vendor/Money`. Put the missing library
  on the test class path. The line gives the JVM's own reason, which is not always a missing type: a class file
  compiled for a newer Java, or one stored where its path does not spell its class name (`wrong name`), fails the run
  the same way. `getPojoClass(Class)` throws that failure for the one class, with the `LinkageError` as its cause.
  `PojoClass.getSuperClass()` and `getEnclosingClass()` throw it where they returned null, `getInterfaces()` where
  its list held a null, and the inherited-field methods for a supertype they reach. So a rule that compares a class
  with its parents, as `NoFieldShadowingRule` does, fails for a class whose parent cannot be read, where it passed
  without having looked at that parent.
  **Enumerating is not stopped by such a class.** `PojoClassFactory.getPojoClasses`, `getPojoClassesRecursively` and
  `enumerateClassesByExtendingType`, and `PojoPackage.getPojoClasses`, return the classes that load, as they have
  since issue 81, and log a warning for each class left out: now also for one whose superclass is missing, which was
  left out without a word, and for a class nested in it, which answered a filter that asks about nesting, as
  `FilterNestedClasses` does, with the JVM's error. So
  `validator.validate(PojoClassFactory.getPojoClasses("com.example"))` still runs without such a class, with the
  warning as the only sign; `validator.validate("com.example")` fails for it. A class file the class loader has no
  class for is passed over, as are a jar's `module-info` and the classes a multi-release jar keeps under
  `META-INF/versions`.
- **`BusinessIdentity.areEqual` and `getHashCode` read the fields of a class and of its parents, and nothing else of
  them** (#294). They read each class through its PojoClass, which needs the methods too, so a parent that could not
  be read, in 0.9.1 as well, was taken for the top of the hierarchy: two objects that differed only in a
  `@BusinessKey` of that parent were equal, with equal hash codes. Now a method or a constructor that names a type
  missing at run time is not looked at, and the keys of such a parent count. A field of a missing type makes the JVM
  refuse the fields of its class, so the keys among them cannot be known: `areEqual` and `getHashCode` then throw the
  JVM's `NoClassDefFoundError`, on every call, where they compared without those keys. A `@BusinessKey` field the JDK
  does not let OpenPojo open fails with the JDK's `InaccessibleObjectException`, which names the module and the
  package to open. `BusinessIdentity.toString` still shows a class through its PojoClass, so for a class that has
  none it throws the `ReflectionException` above, where it ended in a `NullPointerException`. A `BusinessException`
  that names a key shows its field, as `private java.lang.String com.example.Order.id`, without the accessors.
- **A field the JDK does not let OpenPojo reach no longer stops a class from being read** (#149, #117, #110, #131). On
  JDK 16+ that is a field in a package its module does not open: rules work, and a warning names the field.
  `PojoField.get` and `set` on such a field throw a `ReflectionException` naming the `--add-opens` flag that would
  open it: to `ALL-UNNAMED` when OpenPojo is on the class path, to its module `com.openpojo` when it is on the module
  path (#299). A tester that has to read or write such a field fails with that exception. Add
  `NoInaccessibleFieldsRule` to fail the class in place of the warning.
- **Validation fails when ASM is unusable** (#176). Testers need ASM to generate a subclass of an abstract class: the
  class under test, or the type of one of its fields or constructor arguments. When `org.ow2.asm:asm` is missing or
  older than 9.0, validation now fails with a message naming the class and how to fix or skip it, instead of logging a
  warning and passing without testing it, as 0.9.1 did for the class under test and for a field's type. For a
  constructor argument 0.9.1 failed as well, with `Failed to create parameters to pass to constructor`. The one place
  a missing ASM is still a warning is the second instance `GetterTester` reads the getters of final fields on: when
  its constructor takes an abstract type, the getters are read on the first instance alone and the warning names ASM
  (#425). Any ASM 9.x is accepted, not only up to the version OpenPojo was tested with, so a newer ASM 9 release on
  your classpath does not stop abstract classes being tested. An ASM whose jar names no version, as when its classes
  are merged into another jar, is accepted if its API is that of ASM 9.
- **An abstract class is tested with any ASM 9** (#296, #384). ASM reads class files up to the Java release it was
  made for: ASM 9.0 stops at Java 16, and an older ASM 9 often arrives through another dependency. 0.9.1 opened the
  class file of an abstract class with ASM to generate its subclass. When its ASM, 5.0 to 7.1, could not open that
  file, as one compiled for a newer Java release than that ASM reads, the abstract class under test, and a class
  with a field of that type, failed with `Failed to create ClassReader for class [...]`; a class with a constructor
  argument of that type failed with `Failed to create parameters to pass to constructor`, caused by it.
  Now the subclass is generated from what reflection tells of the class, and its class file is not read: those
  classes are tested, whatever ASM 9 is on the classpath, and so is an abstract class that has no class file, as one
  defined at run time.
  The generic types of each constructor are read from the class when its subclass is generated, so an abstract class
  with a constructor whose generic parameter names a class that is missing at test time, as a `List` of a class from
  an optional dependency, is refused with `Cannot generate a subclass of [com.example.Report]: constructor [public
  com.example.Report(java.util.List)] names [com.example.optional.Extra], which is not on the test classpath`, and
  how to leave the class out; put that class on the test classpath.
  `withAccessorsCheckedByBytecode()` reads the class files of the classes whose accessors it checks, which are never
  the JDK's, so it needs an ASM that reads the Java release they are compiled for: 9.1 for Java 17, 9.5 for Java 21,
  9.8 for Java 25, 9.10 for Java 27;
  [ASM for newer class files](https://openpojo.com/1.0/guides/newer-jdks/#asm-for-newer-class-files) has the whole
  table. A class ASM cannot open fails with an `ASMReadException`: it names the accessor and the field, quotes ASM,
  as in
  `Cannot open [class com.example.Card] with ASM [9.0]: java.lang.IllegalArgumentException: Unsupported class file
  major version 65. Put an ASM 9 that reads this class file on the test classpath`, and ends with the other way out,
  validating without `withAccessorsCheckedByBytecode()`. A class that has no class file fails the same way, without
  that advice.
- **Writing a final field yourself** through `PojoField.set` logs one warning per JVM. When the JDK denies the write, the
  exception names the flag that allows it: `--enable-final-field-mutation=ALL-UNNAMED` when OpenPojo is on the class
  path, `--enable-final-field-mutation=com.openpojo` when it is on the module path (#299). For a `static final` field
  and for a record's field it says no JDK allows it.
- **Records** (#151): a record's accessor counts as its getter, so `GetterMustExistRule` and `GetterTester` pass on
  records. `ToStringTester` accepts a record whose `toString()` has the record form, `Name[a=1, b=2]`, with every
  component.
- **Accessors named after the field**: a method named like the field is its getter (`name()`) or setter (`name(..)`,
  including fluent ones that return the instance), on any class, after the `get`/`is`/`set` names (#122). The field
  prefix is stripped first, so `mName` finds `name()`. A class whose `getName()` exists still uses it. A class that
  only has `name()` now gets it tested by `GetterTester`, and fails if `name()` doesn't return the field.
  Such a method is passed over (#201) when it is private, or when a JDK class or interface the class extends declares
  it (`next()` of an `Iterator`, `size()` of a `Collection`, `hashCode()`, `accept(String)` of a
  `Consumer<String>`); a record's accessors are always the getters
  of its components. Any other one is taken, so a `size()` that returns `items.size()` next to a field `size` fails
  `GetterTester`, whose message says why and what to do.
- **`ValidatorBuilder.withAccessorsCheckedByBytecode()`** (#201): while that validator runs, a getter that never reads
  its field, and a setter that never writes it, itself or through a lambda or another method of its class, are passed
  over for the next name tried. So a `getSize()` or `size()` that returns `items.size()` is not the getter of a field
  `size`, and a `setSize(int)` that trims a list is not its setter. A wither, which makes an instance of its class, is
  still a setter. A call on the instance through a supertype is followed into the class's own method. A call of an
  inner or anonymous class or of the class it is nested in, a call of any class handed the instance (or of a nested
  class handed it elsewhere in the class), and a field updater or `VarHandle` count as using every field, since their
  class files are not read. Without it, such an accessor is
  taken and fails `GetterTester` or `SetterTester`. The failure points to this option only for a method named after
  its field, `size()` or `size(..)` (#300). A `getX()`, `isX()` or `setX(..)` that fails, or one named with a getter
  or setter prefix, gets no pointer to it: this option passes over a defective one as well, as a `setCity(..)` that
  writes `street`, so the testers pass and only `SetterMustExistRule` reports the field, as missing a setter. It reads
  bytecode with ASM: building the validator fails without ASM 9.
- **`SetterTester` tests withers** (#201): a setter that returns another instance of its class without setting the
  value on its own, such as `name(..)` or `setName(..)` returning a copy with the new name, is checked on the instance
  it returns, and the instance it was called on must keep its value. 0.9.1 checked the instance it was called on, and
  failed it. A setter that sets the value on its own instance is checked there, whatever it returns, as a node's
  `setParent(..)` that returns its root. An abstract class's setters, such as a builder's that `return self()`, are
  still checked on the instance they were called on.
- **Lombok's accessor names** (#120): for a field whose second letter is upper case, such as `aField`, Lombok names
  the getter `getAField()` where JavaBeans names it `getaField()`. OpenPojo tries the JavaBeans name first, then
  Lombok's, for `get`, `is` and `set`, so a class that has `getaField()` still uses it. A class with only
  `getAField()` now passes `GetterMustExistRule` and gets it tested by `GetterTester`.
- **Sealed classes and interfaces are made from one of their permitted subclasses** (#196), chosen at random, so the
  seed repeats the choice: a field, record component or constructor argument of a sealed type gets one, and testers
  run on a sealed abstract class through one. A permitted subclass that cannot be made is passed over for another; when
  none can, the failure names the sealed type and each subclass tried. 0.9.1 failed with a `VerifyError`, or with an
  `IllegalArgumentException` from `Proxy` for a sealed interface.
  `InstanceFactory.getInstance(..)` refuses a sealed abstract class, since its arguments are meant for a constructor of
  that class; `getLeastCompleteInstance` and `getMostCompleteInstance` make it. The subclass generator itself still
  refuses a sealed class.
- **The subclass of an abstract class is defined next to it** (#177): in the class's own class loader and package,
  through `MethodHandles.privateLookupIn(..).defineClass(..)` on Java 9+ and `ClassLoader.defineClass` on Java 8. It is
  generated once per class, not once per class name, so two classes of the same name in two loaders each get their own.
  When the class's package is out of reach, because its module does not open it to OpenPojo or does not read it, or its
  loader cannot see OpenPojo, the subclass goes in a child of that loader, which can extend only public classes through
  public or protected members.
- **An abstract class no subclass can extend is refused with the reason** (#177), when the subclass is generated: a
  package-private abstract method declared in another package, no constructor that is not private, or a non-public
  class whose package is out of reach. The message says what to do, such as the `--add-opens` or `--add-reads` flag to
  use, or how to leave the class out. 0.9.1
  generated a subclass that failed at its first call, or none at all.
- **Random values can be repeated with a seed** (#178, #298). Every random value comes from one source,
  `RandomSource`. Each validator draws from a seed of its own: the one given to `ValidatorBuilder.withSeed(seed)`, or
  one its builder makes. The failure messages of `GetterTester`, `SetterTester`, `BusinessIdentityTester`,
  `ToStringTester` and `SerializableTester` end with it, as `(random values from ValidatorBuilder.withSeed(42L))`, and
  so does the report of a run. Any other failure while testers run, such as an exception the class under test throws
  or a failure of your own tester, carries it as a suppressed exception, printed with the stack trace. The testers of
  a validator built with that seed draw the same values again on the same OpenPojo version and the same JDK, on any
  thread and whichever tests ran before it. The
  validator restarts the source before each tester from its seed and the name of the class it tests, and OpenPojo's
  testers also do so when you call them directly, such as `new GetterTester().run(pojoClass)`, from a seed of the
  thread that calls them, which their own failure messages name the same way (#203); any other failure, such as an
  exception the class under test throws, carries the seed only in a validator. A tester of your own called directly
  calls `RandomSource.reseed(pojoClass.getClazz())` first. Validating the same class twice with one validator, or
  calling a tester on it twice on one thread, uses the same values, so a loop that ran a tester again to try other
  values tries the same ones; start from a new `ValidatorBuilder.create()` for each try (a builder makes one seed, for
  every validator it builds), or give `withSeed` a few seeds of your own, instead. There is no seed for the whole JVM:
  values drawn outside a validator, such as your own calls to `RandomFactory`, come from a source of the thread's own
  that nothing repeats, and so do values drawn on another thread than the one that runs the validator. A validator
  also logs its seed at DEBUG each time it starts, under the logger `com.openpojo.validation.Validator`, for a run
  that hangs before it can fail. 0.9.1 seeded 14 separate sources from the clock and never reported them.
- **Generated values no longer vary with the JVM or the clock** (#178). Among several registered generators for an
  interface, the one used is picked by class name order rather than hash order, and a random `ZoneId` or
  `TimeZone` is picked from the zone IDs in name order (JDK 27 returns `TimeZone.getAvailableIDs()` in another order in
  each JVM). UUIDs, `DelayQueue` elements,
  `SerializableComparableObject`s and the `hashCode()` and `toString()` of generated interface implementations are
  drawn from the seed. A random `ZonedDateTime`, and the `Instant` and other `java.time` values built from it, is
  within 100 years of the start of 2000 UTC instead of 100 years of now. A `SerializableComparableObject` now equals
  its deserialized copy. A `GregorianCalendar`, which has no generator, still holds the time of the call.
- **Among constructors with the same number of parameters, the same one is used on every JVM start, and a random value
  of a class is no longer made through a constructor that takes its own class when another can be called** (#297, #319).
  The JVM's order decided among those of one length before, and a copy constructor with the fewest parameters was the
  one used: see "Fixed" for the order. Where a tester asks for the constructor with the most parameters, or for the one
  that assigns the most final fields, it is still that one, whatever it takes. `PojoClass.getPojoConstructors()` lists
  the constructors of every class in that order, so its first entry can be another one than before. A class that
  passed only when the JVM listed its other constructor first now fails on every start, and so does one whose shortest
  constructor takes its own class and accepts null while the longer one refuses random values.
- **Every violation is reported, in one error** (#179). The validator runs every rule and tester on every class, then
  fails once, listing each violation under its class, what it skipped and why (synthetic classes, interfaces and enums
  given to testers), and the seed when testers ran. 0.9.1 stopped at the first failing field of the
  first failing class. A run with one violation fails with that violation itself, of the type 0.9.1 threw, and
  anything skipped attached as a suppressed note. The built-in rules, `GetterTester`, `SetterTester` and
  `DefaultValuesNullTester` report every offending field, also when called directly. An exception is kept as a
  suppressed exception of the report, with its stack trace; the same failure twice on one class, thrown from the same
  place, is reported once. A rule or tester called directly through `Violations.evaluate` or `Violations.run` reports
  the same way. A `VirtualMachineError` other than `StackOverflowError`, such as `OutOfMemoryError`, stops the run at
  once, also when it arrives wrapped in another exception (#198). The exceptions are an `OutOfMemoryError` while
  `GetterTester` builds its second instance (#425), which is a warning, and while a random value whose shortest
  constructor leaves a final business key null is made through the constructor with the most parameters (#426), which
  fails the class and lets the run go on. Rules and testers written against 0.9.1 work unchanged
  and report their first violation, and a subclass of a built-in rule or tester that overrides only
  `evaluate(PojoClass)` or `run(PojoClass)` is still called through it. Skips are still logged at WARN.
  `ValidatorBuilder.stopAtFirstViolation()` keeps 0.9.1's behaviour.
- **Optional JDK modules**: the generators for `java.sql`, `java.xml`, `java.desktop` and `java.management` types are
  registered only when those modules are present, so OpenPojo starts on a jlink image without them.
- **Logging** probes SLF4J, then Log4j 2, then `java.util.logging`; 0.9.1 tried Log4j 1 where Log4j 2 now sits.

### Added

- A Log4j 2 logger, `Log4J2Logger` (#154).
- **Packages named `internal` are not API** (#222, #208). Code outside OpenPojo must not use them, and any release may
  change them. They hold the classes OpenPojo's packages share: `business.internal`, `random.internal`,
  `reflection.internal`, `registry.internal` and `validation.internal`, with the packages inside them. Those that were
  public in 0.9.1 are listed under Removed.
- `ASMException` (#296), in `com.openpojo.reflection.java.bytecode.asm`: a failure of OpenPojo's use of ASM. It is
  the abstract parent of `ASMNotLoadedException`, which stays a `RuntimeException` and means there is no ASM OpenPojo
  can use, and of the new `ASMReadException`, which means ASM could not open a class. Its static methods
  `asmNotLoadedException(..)` and `asmReadException(..)` make them, and `ASMNotLoadedException.getInstance` also
  takes a cause. `ASMException.findIn(Throwable)` returns the first `ASMException` among a failure and its causes, or
  null when there is none. `ASMNotLoadedException` declares `serialVersionUID = 1L`, as the other exceptions do
  (#301); 0.9.1 declared none, so one that 0.9.1 serialized is not read back.
- `RandomSource` (#178, #298): the seed of the validator running on the thread, or else of the thread itself
  (`getSeed()`), the source to draw from (`getRandom()`) in your own `RandomGenerator`s, and `reseed(key)` to restart
  it, or `reseed(Class)` to restart it where a tester starts on that class (#203).
- **`PojoClassFactory.getPojoClasses`, `getPojoClassesRecursively` and `enumerateClassesByExtendingType` take any
  number of filters** (#114), as `Validator.validate` and `validateRecursively` do: a class is listed only when every
  filter includes it. With none, or a null array, they list every class, and a null filter is skipped. They replace
  the methods taking one `PojoClassFilter` (see Removed).
- `Violations` (#179): where a rule or tester reports each violation, through the new default methods
  `Rule.evaluate(PojoClass, Violations)` and `Tester.run(PojoClass, Violations)`. `Violations.evaluate(rule, pojoClass)`
  and `Violations.run(tester, pojoClass)` run one and fail with everything it reported.
- `ValidatorBuilder.stopAtFirstViolation()` (#179): fail with the first violation and run nothing after it, as 0.9.1
  did, instead of reporting every violation of the run.
- `ValidatorBuilder.withRandomGenerator(..)`, `withFieldPrefix(..)` and `withSeed(..)` (#180): configuration for one
  validator, applied while it runs and before the JVM-wide `RandomFactory.addRandomGenerator` and
  `AttributeHelper.registerFieldPrefix`, which stay as they were (the prefix registry is deprecated, see below). Two
  validators with different generators, prefixes or seeds run in one JVM, in any order, without affecting each other.
  OpenPojo's static entry points, such as `RandomFactory`, find the configuration of the validator that is running.
  A validator run inside another, from a rule or a tester, uses the seed and configuration of the one already running
  in place of its own, and logs a warning (#298).
- `ValidatorBuilder.withGetterPrefix(..)` and `withSetterPrefix(..)` (#60, #122, #54): accessor prefixes for one
  validator, one per call, tried in the order added and before `get`/`is` and `set`, which are still tried, as is the
  bare name after them; a `get`/`is`/`set` method a prefixed one beats is not tested. `withGetterPrefix("has")` makes
  `hasExtensions()` the getter of `extensions`, for a field of any type whose value the method's return type fits.
  `withSetterPrefix("with")` makes `withName(..)` the setter of `name`, also on a final field: `SetterTester` checks a
  fluent one, which returns the instance, as any setter, and a wither, such as Lombok's `@With`, on the copy it returns.
  A prefix takes the forms `get` and `set` do: Lombok's `withAField(..)` for `aField`, `withActive(..)` for `isActive`,
  and the name without a field prefix. A method found through one must be static exactly when its field is, and a static
  one that returns an instance of its class is a factory, not a setter, even of a static field. An abstract one is
  passed over for the next name. There is no JVM-wide registry for them.
- `EqualsAndHashCodeTester` (#187): tests the `equals` and `hashCode` of any class that overrides `equals`, records
  included, by building equal instances and instances that differ in one field. A final field is varied through the
  constructor argument it is assigned from, never by writing it. It logs which fields take part in `equals`;
  `strict()` also fails on a field left out of `equals` or one it could not vary, except fields named in its
  constructor, which the tester also leaves at their constructed values. The class is final (#301).
  It needs every field of the class and of its own superclasses: one OpenPojo cannot reach, as in a module that does
  not open the package, fails the class with the `--add-opens` flag to start the test JVM with (#299).
  A final field the constructor gives a new value in each instance, such as a random UUID or the next number of a
  sequence, counts as left out of `equals` when instances that differ in it are equal; when it keeps any two instances
  from being equal, the tester warns that it checks `equals` only against the instance itself, null and another type,
  and `strict()` fails unless the field is named in its constructor (#200). It warns the same way about an abstract
  class whose `equals` uses an abstract method, such as the `size()` and `get(int)` of an `AbstractList`, which the
  generated subclass implements with a random value per instance; `strict()` always fails on such a class. A final
  field no constructor argument is assigned to as it is, such as one the constructor clamps, is varied through an
  argument of a type that can hold it, changed until the field differs; a field it still cannot vary is reported with
  the reason, such as an enum with one constant, a nested bean whose random values are all alike, or a new object
  whose `equals` is identity, such as an `AtomicLong` the constructor makes.
  It also varies the final fields a class inherits, such as one its constructor passes to `super(...)`.
- **A setter that fails `SetterTester` is told what it did** (#300), from what the class's fields held before the
  call and hold after it: `[setCity(..)] changed field [street] to the value instead`, or it changed no field the
  class declares to the value, or it changed its own field to another value than the one it was given. A field that
  already held the value before the call is not named.
- `GetterTester` and `SetterTester` skip the fields named in their constructor, for example
  `new GetterTester("derived")`, on every class they run on (#66; thanks to Roberto Rios, #90). `new GetterTester()`
  is unchanged.
- `PojoClass.isRecord()` and `PojoClass.isSealed()`, false on JDKs without records or sealed types.
- `PojoClass.getInheritedPojoFields(..)` and `PojoClass.getAllPojoFields(..)` (#101): the fields a class inherits, and
  its own `getPojoFields()` followed by those. The walk goes from each type to its interfaces, each followed by its own
  supertypes, then to its superclass: depth-first, the order the JVM looks a field name up. An interface reached twice
  is listed once. Every field met is kept: static, private and synthetic fields, interface constants, the fields of JDK
  classes, and shadowed fields. An overload taking a type stops the superclasses there: for a class, up to and including
  it; for an interface, up to the last class that implements it. The interfaces of every class walked are still walked
  to the top of their tree, so the result is always the start of the whole walk. Both take any number of
  `PojoFieldFilter`s, the new interface for leaving fields out, such as `getAllPojoFields(field -> !field.isStatic())`
  or `field -> !field.getDeclaringPojoClass().isInterface()`. A field is kept only when every filter includes it. All
  four are default methods, so a class of your own that implements `PojoClass` gets them without a change. From JDK 16
  the fields of a JDK superclass can not be reached without `--add-opens`: stop at your own topmost class with the type,
  or keep only the fields you can reach with the filter `PojoField::isAccessible`.
- `PojoField.isAccessible()`, and `PojoMethod.isAccessible()` for methods and constructors (#194).
- `NoInaccessibleFieldsRule`, a final class (#301).
- `PojoClass.getSourcePath()` and `PojoMethod.getGenericParameterTypes()` are no longer marked "Do not use, still in
  experimental mode" (#301). Their Javadoc says what they return: the URI of the class file as text, and the JDK's own
  answer, which for a constructor can be shorter than `getParameterTypes()`.
- Random generators for `LocalDate`, `LocalDateTime`, `LocalTime`, `OffsetDateTime`, `OffsetTime`, `Duration`, `Period`,
  `Year`, `YearMonth`, `MonthDay` and `ZoneOffset`, built through their public factory methods, and for `JobStateReason`.
- Random generators for JDK types with no public constructor, or abstract ones, so fields of these types need no
  `--add-opens` (#194): `Optional` (holding a value of its type argument), `OptionalInt`, `OptionalLong`,
  `OptionalDouble`, `Currency`, `Pattern`, `InetAddress` and its IPv4 and IPv6 subclasses, `InetSocketAddress`, the
  `java.nio` buffers, `Charset`, `Clock` (a fixed clock), `InputStream`, `OutputStream`, `Reader` and `Writer` (in
  memory), `NumberFormat` and `DateFormat` (in the root locale, dates in UTC), `DateTimeFormatter`, `MathContext` and
  `Void`. Each draws from `RandomSource`, so a seed repeats it on the same JDK. A `CharSequence` is still always a
  `String`.
- A random generator for `java.io.File` (#232): a random relative path, which need not exist, drawn from
  `RandomSource`. 0.9.1 built a `File` through whichever one-argument constructor the JVM listed first, and that order
  can change from one run to the next; through `File(URI)` it refused the random `http` URI, so a bean with a `File`
  field failed in about half the runs on JDK 11.
- `getPojoClassesRecursively("java.lang")` and other JDK package scans work on Java 9+ by reading the runtime image
  (`jrt:/`).
- `Automatic-Module-Name: com.openpojo` in the jar manifest.

### Deprecated

- **`AttributeHelper.registerFieldPrefix`, `unregisterFieldPrefix` and `clearRegistry`** (#204), removed in 2.0. A
  registered prefix applies to every later test in the JVM; give it to the validator that needs it with
  `ValidatorBuilder.withFieldPrefix(..)` instead. They work as before until 2.0: a registered prefix is still tried,
  after a validator's own, and registering or unregistering one still clears the `PojoClass` cache.
- **Types that were never meant as API are deprecated, and removed in 2.0** (#301). They work as before until then,
  but for one cast noted below, and javac warns where your code names one. A build that turns warnings into errors has
  to move off them first, or add `@SuppressWarnings("deprecation")` where nothing replaces one yet; compiled for Java
  8, javac also warns on the import, so write the full name in place of it there. From 2.0 the API is the validator
  and its builder, the rules and testers, business identity, `RandomGenerator`, `RandomFactory`, `RandomSource`,
  `InstanceFactory`, `PojoClassFactory` and its filters, `PojoClass` and the types it hands out, and the exceptions.
  The names on the left are below `com.openpojo`:

  | Deprecated | Use instead |
  |---|---|
  | `validation.utils.ValidationHelper` | `ValidatorBuilder`, and `InstanceFactory` to make instances |
  | `validation.affirm`, that is `Affirm` and the affirmation types | in a test, your test framework's own assertions; in a rule or tester, `Violations.add(..)` |
  | `validation.utils.IdentityHandlerStub`, `business.identity.impl.DefaultIdentityHandler` | your own `IdentityHandler`, registered with `IdentityFactory.registerIdentityHandler(..)` |
  | `registry.ServiceRegistrar`, `registry.Service`, `random.service.RandomGeneratorService`, `reflection.service.PojoClassLookupService` | `ValidatorBuilder.withRandomGenerator(..)` or `RandomFactory.addRandomGenerator(..)`; `PojoClassFactory`. Reading the registered types or the default generator has no replacement yet |
  | the built-in generators in `random.awt`, `random.collection`, `random.generator`, `random.impl` and `random.map`, with `BaseCollectionRandomGenerator` and `BaseMapRandomGenerator` | `RandomFactory.getRandomValue(type)`; for a type of your own, a `RandomGenerator` |
  | `random.ParameterizableRandomGenerator` | nothing yet: a generator for a generic type keeps implementing it |
  | `log`, that is `Logger`, `LoggerFactory`, `MessageFormatter`, `JavaLogger`, `SLF4JLogger` and `Log4J2Logger` | nothing before 2.0, which logs through the JDK's own logging |
  | `reflection.utils.AttributeHelper`, now the whole class | `ValidatorBuilder.withFieldPrefix(..)` |
  | `reflection.java.load.ClassUtil`, `reflection.java.Java` | the JDK: `Class.forName(name, true, Thread.currentThread().getContextClassLoader())` loads as `loadClass(name)` does, and throws for a class it cannot load where that returns null; the text itself |
  | `reflection.coverage`, that is `CoverageDetector`, the four detectors, `PojoCoverageFilterService` and its factory; `reflection.adapt.PojoClassAdapter` | nothing yet: a register for coverage tools is planned for 1.x |

  OpenPojo's own rules, testers and identity code no longer call `ValidationHelper`, `Affirm`, `IdentityHandlerStub`,
  `DefaultIdentityHandler`, `AttributeHelper`, `ClassUtil`, `MessageFormatter` or the `Java` constants: each of those
  passes its calls on to the code OpenPojo uses. `DefaultIdentityHandler.getInstance()` still returns the handler
  `IdentityFactory` holds, whose class is now an internal one: code that casts it to `DefaultIdentityHandler`, or
  tests it with `instanceof`, no longer finds that class.

### Removed

- **Log4j 1 support**: `com.openpojo.log.impl.Log4JLogger` is gone (#160). Log4j 1.x has been end of life since 2015.
- **Classes that were public only so that OpenPojo's own packages could share them** are now in `internal` packages
  (#208), so that 1.x can change them. The names on the left are below `com.openpojo`; where your code used one, use
  what is on the right instead:

  | Moved | Use instead |
  |---|---|
  | `validation.impl.DefaultValidator` | `ValidatorBuilder`. In place of a subclass, implement `Validator` and pass its calls on to the one the builder returns |
  | `validation.utils.CloseableHelper`, `SameInstanceIdentityHandlerStub`, `ToStringHelper` | your own; `ValidationHelper` and `IdentityHandlerStub` stay, deprecated |
  | `reflection.impl.PojoClassImpl`, `PojoMethodImpl`, `PojoParameterImpl`, `PojoFieldFactory`, `PojoMethodFactory`, `PojoPackageFactory`, `PojoParameterFactory`, `ParameterizableFactory` | `PojoClassFactory`, and the `PojoClass` it returns |
  | `reflection.cache.PojoCache`, `reflection.service.impl.DefaultPojoClassLookupService` | `PojoClassFactory.getPojoClass(Class<?>)`; for a class by name, `getPojoClass(Class.forName(name, true, Thread.currentThread().getContextClassLoader()))` |
  | `reflection.java.packageloader`, with its `env`, `impl`, `reader` and `utils` packages | `PojoClassFactory.getPojoClasses` and `getPojoClassesRecursively` |
  | `reflection.java.bytecode.ByteCodeFactory`; everything in `reflection.java.bytecode.asm` except `ASMNotLoadedException`, with its `method` and `method.impl` packages | `InstanceFactory`, which generates the subclass an abstract class needs |
  | `reflection.construct.utils`, `reflection.facade.FacadeFactory`, `reflection.java.type` and `reflection.java.version`, with their `impl` packages, `reflection.utils.ObjectToString` and `ToStringHelper` | your own; `AttributeHelper` stays, deprecated |
  | `reflection.adapt.impl`, `reflection.coverage.service.impl` | the detectors in `reflection.coverage.impl`, and `PojoCoverageFilterServiceFactory` |
  | `random.service.impl.DefaultRandomGeneratorService`, `RandomGeneratorAdapter`; `random.dynamic`; `random.thread.GeneratedRandomValues` | `RandomFactory` |
  | `random.util`, `random.collection.util.CollectionHelper`, `random.map.util.MapHelper`, `random.generator.time.util.ReflectionHelper` | your own |
  | `business.cache` (its `BusinessKeyFieldCache` is gone, #270), `business.utils`, `business.identity.BusinessValidator`, `HashCodeGenerator` and `IdentityEvaluator` | `BusinessIdentity`, or an `IdentityHandler` registered with `IdentityFactory` |

- **`com.openpojo.cache`**, that is `CacheStorage`, `CacheStorageFactory` and their two implementations, is gone (#208).
  `BusinessIdentity` was its only user in OpenPojo and no longer needs it. In your own code, use a `java.util.Map`.
- **`AttributeHelper.getAttributeName(Field)`**, deprecated since 0.9.1, is gone (#204). Use
  `AttributeHelper.getFieldNameVariations(Field)`, which works until 2.0 removes the class (see "Deprecated") and
  whose last entry is what `getAttributeName` returned. For a field named exactly as a registered prefix, it holds
  the field's own name where `getAttributeName` threw a `ReflectionException`.
- **`PojoClassFactory.getPojoClasses(String, PojoClassFilter)`, `getPojoClassesRecursively(String, PojoClassFilter)`
  and `enumerateClassesByExtendingType(String, Class<?>, PojoClassFilter)`** are replaced by methods taking
  `PojoClassFilter...` (#114). Code that passes one filter compiles unchanged, and so does a bare `null`, which javac
  now warns about. Code compiled against 0.9.1 must be recompiled (Upgrading step 10).

### Performance

- **Hashing a case-insensitive `String` key is faster and creates no garbage** (#281). `BusinessIdentity.getHashCode`
  looks up each character of a `@BusinessKey(caseSensitive = false)` text in a table, where 0.9.1 built a lower-case
  copy of the text. One call, for an object with one such key of 8 to 24 characters, with the one pass below (#288)
  as well:

  | Key | 0.9.1 | 1.0.0 | |
  |---|---|---|---|
  | Mixed-case English | 64-74 ns, 59 bytes | 30-39 ns, 0 bytes | about 2 times faster |
  | Lower-case English | 47-52 ns, 0 bytes | 30-35 ns, 0 bytes | about 1.5 times faster |
  | Greek, capitals and small letters mixed, with `Σ` | 705-823 ns, 328 bytes | 37-41 ns, 0 bytes | about 19 times faster |
  | Greek names | 125-126 ns, 49 bytes | 29 ns, 0 bytes | about 4 times faster |

  Measured on JDK 21 with 8 threads on an Apple M1 Max; other machines will differ. The table takes 128 KB and about
  4 ms to build, once, when the first such key is hashed, so a JVM that hashes none never builds it (#317). Text with
  characters outside the Basic Multilingual Plane, such as emoji, takes a slower route that still builds a copy, and is
  slower than 0.9.1 for such a key: about 1.6 to 1.9 times its time.
- **`BusinessIdentity.getHashCode` and `areEqual` read each business key once and create no garbage for the keys
  measured below** (#288). For an
  object no registered `IdentityHandler` takes, they check each key as they hash or compare it. 0.9.1 checked every key
  first, then read them all again, and looked the handler up two or three times. One call, where a key is a mixed-case
  `@BusinessKey(caseSensitive = false)` text of 8 to 24 characters and the three-key class adds a case-sensitive text
  and an `Integer`:

  | Call | 0.9.1 | 1.0.0 | |
  |---|---|---|---|
  | `getHashCode`, 1 key | 64-75 ns, 59 bytes | 29-33 ns, 0 bytes | about 2.2 times faster |
  | `getHashCode`, 3 keys | 119-149 ns, 59 bytes | 52-57 ns, 0 bytes | about 2.4 times faster |
  | `areEqual`, equal objects, 1 key | 79-88 ns, 0 bytes | 45-49 ns, 0 bytes | about 1.8 times faster |
  | `areEqual`, equal objects, 3 keys | 162-184 ns, 0 bytes | 99-114 ns, 0 bytes | about 1.6 times faster |
  | `areEqual`, the first key differs, 1 key | 65-84 ns, 0 bytes | 28-34 ns, 0 bytes | about 2.4 times faster |
  | `areEqual`, the first key differs, 3 keys | 98-120 ns, 0 bytes | 52-67 ns, 0 bytes | about 1.8 times faster |

  Measured as above. A primitive key is still boxed when it is read, as in 0.9.1: on JDK 21, 16 bytes for an `int`,
  24 for a `long` or a `double`, where the JIT does not remove the box. An array of primitives and a case-insensitive
  `Character` or `StringBuilder` key allocate too.
  A key's own `equals` or `hashCode` can now run before what is missing has been found. The error
  is the same, unless that code fills the missing key in or throws: what it throws comes out as it is, where 0.9.1
  reported what was missing (#374). So an object that reaches itself through one of its keys gives a
  `StackOverflowError` also when a key after that one is missing. Each registered `IdentityHandler` is asked once per
  object whether it takes it, for both objects before either is validated; its `validate`, then `generateHashCode` or
  `areEqual`, are called as before.

- **The first `equals` or `hashCode` through `BusinessIdentity` takes less than half the time** (#294, #317). It reads
  the fields of the class and its parents and builds no PojoClass, so the methods are not read and most of OpenPojo is
  not loaded. In a fresh JVM the first `equals` of a class with two keys, one of them in its parent, takes 15-18 ms and
  loads 14 of OpenPojo's classes; 0.9.1 took 49-62 ms and loaded 150. Measured on JDK 21 on an Apple M1 Max. Later
  calls cost what they did.

### Fixed

- `XMLGregorianCalendarRandomGenerator` builds values using proleptic Gregorian dates (`Instant` / `OffsetDateTime`)
  and `TimeZone.getDefault().getOffset(epochMillis)` across the full timestamp range (both negative BCE and positive
  CE years), mapping year `0` to `-1` and clamping `0-02-29` to `-1-02-28`, so generated values always answer
  `hashCode()` and `equals()` in every time zone (#331; thanks to M7MEDpro).
- A field whose generic type holds a bounded type variable, a bounded wildcard or a generic array no longer fails
  every tester with a `ClassCastException` or "Failed to create parameters to pass to constructor" (#318; thanks to
  Beehtrix). OpenPojo cast the resolved `Type` straight to `Class`, so a `Set<T>` with `T extends Comparable<T>`, an
  `EnumSet<E>` with `E extends Enum<E>`, an `EnumMap<K, V>` with `K extends Enum<K>`, a `List<T[]>` or a
  `Map<String, ? extends Collection<String>>` failed `GetterTester` and `SetterTester`, and a constructor taking `T`
  or `T...` could not be called. A type variable or wildcard now erases to its first bound's erasure, a generic array
  to an array of its erased component, and an `EnumSet` or `EnumMap` whose element or key type erases to a non-enum
  gets a basic value.
- A sorted collection of `Comparable`, or a sorted map keyed by it, no longer fails `GetterTester` and `SetterTester`
  with a `ClassCastException` on most runs (#398; thanks to algabis). Each element was generated as a registered type
  picked anew, so a `TreeSet<Comparable>` got a `Long` and a `Year` and could not compare them. Now one type is picked
  for the whole collection. This covers `SortedSet`, `NavigableSet`, `TreeSet`, `ConcurrentSkipListSet`,
  `PriorityQueue`, `PriorityBlockingQueue`, `SortedMap`, `NavigableMap` and `TreeMap`, and element types that erase to
  `Comparable`, such as `T extends Comparable<T>`. An element type that isn't `Comparable`, such as `TreeSet<?>`,
  `SortedSet<T>` with an unbounded `T`, or `T extends Serializable & Comparable<T>`, failed on every run or nearly, and
  is now filled with one registered type that is `Comparable` and of that type.
- An exception thrown by the class under test, such as a setter or constructor that rejects its argument, is reported
  with the method or constructor that threw it, what it threw and its root cause (#198), as in `[public void
  com.example.Pojo.setName(java.lang.String)] threw java.lang.IllegalArgumentException: name must not be empty`. 0.9.1
  reported a bare `ReflectionException` with no message. `PojoMethod.invoke` throws a `VirtualMachineError` other than
  `StackOverflowError` that the method throws, or that causes what it throws, as it is, instead of wrapping it in a
  `ReflectionException`, so a tester that handles exceptions can no longer report an `OutOfMemoryError` as a violation
  and go on; "Behaviour changes" names the two exceptions.
- The `PojoClass` cache (#197) is keyed by the class, not its name, so a class of the same name from another class
  loader no longer gets the first loader's `PojoClass`. An entry is kept while its class is reachable instead of being
  dropped by every garbage collection, and never keeps a class loader alive. Registering or unregistering a field
  prefix with `AttributeHelper` clears the cache, so it takes effect at once instead of after the next collection.
  The cache of a validator built with `withFieldPrefix` follows the same rules.
- `BusinessIdentity` finds the `@BusinessKey` fields of a class by the class, not its name (#270). A class of the same
  name from another class loader used to get the first one's fields, so `getHashCode` and `areEqual` threw a
  `ReflectionException`, or `areEqual` ignored a key only the second class declares and returned true for objects that
  differ in it. It took one copy of OpenPojo serving several class loaders, as in a container's shared library folder or
  a hot reload. Using `BusinessIdentity` on a class no longer keeps its class loader alive either.
- The caches behind `PojoClassFactory` and `BusinessIdentity` are safe to use from several threads at once (#146;
  thanks to Alisha-0321), so concurrent validation no longer risks a corrupted cache.
- `BusinessIdentity.areEqual` finds two objects different when one's key value is null, an array or text and the other's
  is not, whichever object is asked (#285). It threw a `NullPointerException` when one key array held null where the
  other held an array or, for `@BusinessKey(caseSensitive = false)`, text, and an `IllegalArgumentException` when it
  compared an array with a value that is not one. A case-insensitive text key also equalled any value that printed as
  the same text, as `"5"` and the integer 5 in a field of type `Object`, but not the other way round.
- Two objects equal by a `@BusinessKey(caseSensitive = false)` text have the same hash code in every locale (#281), so a
  `HashSet` holding one finds the other. The hash followed the JVM's default locale, so `TITLE` and `title` hashed
  differently in a Turkish one, and `ΟΣ` and `οσ` in any. The hash code of such a text can differ from 0.9.1's when it
  has letters such as `Σ`, `ς` or `İ`, or when the default locale has its own case rules, as Turkish does.
- `BusinessIdentity` no longer depends on the context class loader of the thread that calls it first (#292). OpenPojo
  starts its logging the first time it logs, and looked up its own logger classes through that thread's context class
  loader. When that loader could not see OpenPojo, the start failed, and from then on every `equals` or `hashCode` of a
  class whose first use logs something threw `NoClassDefFoundError: Could not initialize class
  com.openpojo.log.LoggerFactory`, on every thread, until the JVM was restarted. A getter that does not return its
  field's type is enough to log, as `Optional<String> getNick()` over a `String nick`. It took an application started
  from an executable jar whose first such call ran on a `ForkJoinPool.commonPool()` thread, as in a parallel stream; a
  thread with no context class loader; or SLF4J in a class loader below the one that holds OpenPojo. OpenPojo now loads
  its own classes, and looks for SLF4J, Log4j 2 and `java.util.logging`, through the class loader that loaded OpenPojo.
  A logging library that only a class loader below it holds is not used: OpenPojo logs through the next one it finds.
  JUnit and TestNG are looked for the same way: with either one only in a class loader below OpenPojo's, every check
  of a rule or tester failed with `NoClassDefFoundError: org/junit/Assert`, or `org/testng/Assert`; OpenPojo now
  reports failures with its own `AssertionError` there.
- On a thread with no context class loader, scanning a package and looking a class up by name use the class loader
  that loaded OpenPojo (#292). The scan threw a `NullPointerException`, ASM was reported missing, and no assertion
  library was found. A random value for an interface is a proxy made in the interface's own class loader; it threw
  `IllegalArgumentException: ... is not visible from class loader` when the context class loader was missing or could
  not see the interface.
- Testers on abstract classes the subclass generator could not extend (#177, #115). The generated subclass implements
  abstract methods inherited from interfaces and abstract superclasses, not only those the class declares; returns the
  class a generic return type is bound to, so the `get()` of an `implements Supplier<String>` returns a `String`; and
  extends classes that are not public, have package-private abstract methods or are loaded by a loader other than the
  system class loader. 0.9.1 failed these with `AbstractMethodError`, `IllegalAccessError` or `NoClassDefFoundError`.
- The generated subclass of an abstract class returns, from each method it implements, the same value on every call to
  the same instance (#200). A new random value on each call made the inherited `hashCode()` of an abstract
  `AbstractList` subclass, whose `size()` was generated, loop for ever.
- An abstract class compiled for Java 1.4 or older failed with `VerifyError: Illegal type in constant pool` when one of
  its abstract methods returns an object (#384). The generated subclass had the class file version of the class it
  extends; it has Java 8's now, whatever release that class was compiled for.
- An abstract class with a multi-dimensional array constructor argument, such as `int[][]` or `String[][]`, failed
  with `VerifyError: Bad local variable type` (#202). The generated subclass now passes every constructor argument on
  to the class's constructor from the right slot.
- Random `java.time` values on JDK 16+ (#149, #131).
- `SerializableTester` on a class whose superclass is a JDK class, such as a custom exception or a subclass of
  `ArrayList` or `Date` (#195). On JDK 16 and later 0.9.1 failed every such class with the JDK's
  `InaccessibleObjectException`. On JDK 11 a subclass of `Date` failed as well when ASM 5.0 to 7.1 was on the class
  path. The tester now fills the fields of the class and of its own superclasses up to the first JDK class, which
  serializes its own state, and leaves static fields alone; it used to write a random value into a null static
  field. A JDK class is one the boot or platform class loader loads, such as `java.sql.Timestamp`;
  `EqualsAndHashCodeTester` stops at the same classes when it looks for inherited final fields.
- A field whose type is an abstract JDK class, such as `TimerTask`, `ResourceBundle`, `MessageDigest` or `Certificate`,
  failed in 0.9.1 (#194): on JDK 16 and later with the JDK's `InaccessibleObjectException`, and before JDK 16, with
  ASM 5.0 to 7.1 on the class path, with "Prohibited package name" or, as on JDK 11, an error of ASM's. The generated
  subclass of a `java.*` class is now named under `com.openpojo.generated`.
- A JDK class whose only constructors OpenPojo cannot call, such as `java.util.regex.Matcher` on JDK 16+, fails with a
  message that names it and says to register a `RandomGenerator` for it (#194). When the class has a public
  constructor, such as `StackTraceElement` or `ThreadGroup`, OpenPojo uses that one instead of failing on a private one.
- A class with several constructors of the same number of parameters is made through the same one on every JVM start
  (#297): the first by the names of their parameter types as `Class.getName()` gives them, so `Money(String)` before
  `Money(BigDecimal)`, as `java.lang.String` is before `java.math.BigDecimal`. An array's name begins with `[`, so
  `Money(String[])` is before both. OpenPojo took the first one the JVM listed, in 0.9.1 too, and the JVM's order can
  change from one start to the next. A class that passed only when the JVM listed its other constructor first now
  fails on every start.
- `InstanceFactory.getInstance(pojoClass, (Object) null)` no longer gives the null to a constructor that takes a
  primitive there (#297): beside `Money(int)` it goes to `Money(String)`, where the call failed whenever `Money(int)`
  was listed first. For a class with `Money(int)` alone the call fails with "No matching constructor", where 0.9.1
  gave the null to that constructor and threw a `ReflectionException` with the JDK's message: none on JDK 11, the
  text of a `NullPointerException` from JDK 18 on.
- A class with a copy constructor can be made (#319). A constructor that takes its own class or an array of it, such as
  `Money(Money)`, needs an instance of the class, so a random value of the class, and the plain instance most testers
  start from, is made through it only when no other can be called: `Money(String, int)` is used before `Money(Money)`,
  though it has more parameters. OpenPojo used the constructor with the fewest parameters, in 0.9.1 too, so such a class
  failed under `GetterTester` and `SetterTester`, and so did a class with a field of its type.
  `PojoClass.getPojoConstructors()` lists constructors in the order of preference, and the first that can be called is
  used, with no other tried when it throws: those that do not take their own class first, each group fewest parameters
  first, then by parameter type names. Where a tester asks for the constructor with the most parameters, or for the one
  that assigns the most final fields, it is still that one, whatever it takes. A class whose constructors all take it,
  such as a tree node with `Node(Node parent)`, is made through the shortest, as before.
- Scanning a package no longer logs about ten warnings from `JavaClassPathClassLoader` (#129). It warned about every
  class path entry it could not read as a jar and every class path property the JVM does not set: `target/classes`,
  `target/test-classes`, an IDE's output folders, `.`, native library and Java extension folders, and
  `sun.boot.class.path` and `java.ext.dirs`, which JDK 9 removed. None of them cost a class: the classes in a class path
  directory, and the jars in an extension folder, are found through the class loader. Those are now logged at DEBUG, as
  is each jar it reads, which was INFO. An entry whose name ends in `.jar` or `.zip` that fails to read, or that does
  not exist, is still a warning, except a jar missing from inside the JDK (`java.home`), such as `sunrsasign.jar`, which
  JDK 8's boot class path lists but the JDK does not ship. Classes are found as before.
- A jar that fails to read is named with the reason (#246): the warning `Failed to load entries from: [x.jar]` now ends
  with the exception that stopped it, such as `java.util.zip.ZipException: zip END header not found`. A jar that opens
  but whose entries cannot be listed, as one with a malformed entry comment on JDK 11, gets that warning too; it was
  taken as a jar with no classes, and nothing was logged. The class path scan closes each jar once it has read it; it
  kept every one open. A jar read through the JDK's cache of open jars, which class loaders share, is left open.
- Scanning a package that the class loader finds in a jar OpenPojo then fails to read fails with a
  `ReflectionException` that names the jar and the reason (#246). 0.9.1 failed with a `NullPointerException` when the
  jar could not be opened, and found no classes, without a message, when its entries could not be listed. A jar the
  class loader cannot open either is not found by the scan: the warning above is the only sign that its classes were
  not checked.
- A package scan finds classes when a folder or the package name contains non-ASCII characters (#312). The scan
  used to look for one character per byte of the URL's UTF-8 escapes, so it looked in `cafÃ©` for `café`.
  `PojoClass.getSourcePath()` gave `cafÃ©` too, for a class in such a folder or in a jar below one, and now names the
  path as it is. A `%` in a class loader's URL that two hex digits do not follow, as in `50%off`, is kept, where
  reading the URL threw a `NumberFormatException`. Escaped bytes that are not UTF-8, such as Latin-1's `%E9` for `é`,
  are not guessed at: they are read as U+FFFD, the replacement character, where each used to be read as Latin-1.
- Classes in a folder on a Windows network share are found when the class loader's URL names the server, as
  `file://server/share/classes/` does (#43, #247). The folder was looked up as `\\server@server\share\classes`, so the
  scan failed. `PojoClass.getSourcePath()` also works for a class in a jar on a share, where it threw "Relative path in
  absolute URI". Both still fail for a server name that is not valid in a URI, such as one with an underscore or WSL's
  `wsl$`.
- `GetterTester` and `SetterTester` on classes compiled for Java 17+ (#145): OpenPojo uses ASM 9.
- A boolean field named with a registered prefix and then `is`, such as `mIsDefault`, finds its `isDefault()` getter
  and `setDefault(...)` setter (#104; thanks to Francisco Noriega, #106).
- The accessors of a field whose name starts with `i`, such as `getId()` and `setId(..)`, are found under a Turkish or
  Azerbaijani default locale (#282), where the upper case of `i` is a dotted `İ`. 0.9.1 looked for `getİd()`, so
  `GetterMustExistRule` and `SetterMustExistRule` failed a correct class, and `GetterTester` and `SetterTester` passed a
  broken one without testing the field. A getter or setter spelled with the dotted capital, as `getİd()`, is no longer
  found under those locales; it never was under any other.
- An array mismatch message gives the expected and the actual element the right way round. For `{1, 2}` expected
  against `{1, 3}`, 0.9.1 printed `expected <3> but was <2>` (#315; thanks to lw-liuwang).
- A tester no longer leaves an identity handler registered for the rest of the JVM (#311). `ToStringTester` left one
  on every run, and `BusinessIdentityTester`, `GetterTester` and `SetterTester` one for every class they failed.
  `GetterTester` and `SetterTester` run on several threads could also leave one when two threads tested with the same
  instance, such as a `Boolean` or an enum constant, because each removed whichever handler took the value, not the
  one it had registered. Every `BusinessIdentity` call asks the registered handlers one by one, so each handler left
  behind slowed every later `equals`, `hashCode` and `toString` in that JVM, and kept the class it was registered for
  from being unloaded. Measured on JDK 21 with 0.9.1, one `hashCode()` took 37 nanoseconds before any tester ran, 13
  microseconds after 1,000 `ToStringTester` runs and 1.7 milliseconds after 100,000.
- A package run finds the classes of a module that has its test folder patched into it (#414). In a Maven build with a
  `module-info.java`, Surefire runs the main code as a module and patches the test classes in. For a package that also
  held a test class, `validate(package, ..)`, `validateRecursively(..)` and `PojoClassFactory.getPojoClasses(..)` then
  saw the test folder's classes only, so a run could pass without checking the model. On Java 9 and later a package run
  now also asks the JVM's modules for their classes. Such a run validates the model's classes together with the test
  classes, as it does without a `module-info.java`; a filter leaves the tests out. A sub-package the build does not open
  fails with the flag that opens it. A module jar without folder entries is found too, where the run failed with
  `Package [..] is not valid`.
- An enum whose constants have bodies, such as `ADD { int apply(int a, int b) { return a + b; } }`, no longer fails
  every tester with `Cannot reflectively create enum objects` (#313). The compiler makes a class for each such constant
  (`Operation$1`), whose superclass is the enum, and `PojoClass.isEnum()` answers false for it, as `Class.isEnum()`
  does. So `FilterEnum` and `FilterNonConcrete` kept it and the validator ran testers on it. Both filters now leave such
  a class out, and the validator runs rules on it and no testers, as on the enum itself. What `PojoClass.isEnum()` and
  `isConcrete()` answer for it has not changed. A class declared inside such a body, such as an anonymous `Runnable`
  (`Operation$1$1`), failed every tester too, because its constructor takes the class of the constant and no value of
  that class could be made. A random value asked for the class of a constant is now that constant.
- Registering a random generator while another thread draws values or runs a validator no longer fails that thread
  with a `ConcurrentModificationException` (#314). The registry of generators was written under a lock and read
  without one. A suite that runs its classes in parallel met it when one class called
  `RandomFactory.addRandomGenerator` in its set-up while another validated. The collection that
  `RandomGeneratorService.getRegisteredTypes()` returns now holds the types registered at the time of the call; it
  no longer follows later registrations.
- `SerializableMustHaveSerialVersionUIDRule` no longer fails an enum, the class of an enum constant that has a body, or
  a `Serializable` record (#315). Java does not check the field for them: an enum's `serialVersionUID` is always `0L`
  whatever the enum declares, and a record is read back whatever number either side has. The rule now leaves such a
  class alone, also when it declares the field. 0.9.1 failed every enum and every `Serializable` record that did not
  declare one.
- `NoFieldShadowingRule` no longer fails a static field that has the name of a static field of a superclass, such as a
  `private static final Logger LOG` declared in a parent and in a child (#315). Each class has its own, and no object
  carries both. A pair in which either field is an instance field fails as before. 0.9.1 failed the static pair too,
  unless it was the `long serialVersionUID` of a `Serializable` class.
- `BusinessIdentity.toString` no longer ends in a `StackOverflowError` for an object that leads back to itself
  (#316). A class with a constant of its own type, such as `Money.ZERO` or a singleton's `INSTANCE`, overflowed the
  stack on every call: `toString` prints static fields, so the constant printed itself without end. Two objects that
  hold each other did the same. An object is now printed in full once a call, and where a field leads to an object
  the call has already printed, that object is shown as its class name and hash alone:
  `com.example.Money [@1b2c: ZERO=com.example.Money [@3d4e: ZERO=com.example.Money [@3d4e: ...], amount=0], amount=1]`.
  Static fields are printed as before. `PojoClass.toString(Object)` stops the same way, and `SerializableTester`,
  which prints the instance it tests, no longer fails on such a class. What changes for a class that printed before:
  an object the call meets again with no loop, such as one that two fields hold or that the elements of a list share,
  is printed in full the first time and as `com.example.Line [@5f6a: ...]` after that; in 0.9.1 it was printed in
  full each time. The same holds for an object that prints itself through its parent's `PojoClass` and then through
  its own: as a field of another printed object, the second of the two is short.

### Dependencies

All of these stay optional; add the ones you use to your test classpath. Each 1.0.0 version is the newest release that
runs on Java 8 (#171).

| Dependency | 0.9.1 | 1.0.0 |
|---|---|---|
| ASM | 5.0 to 7.1 | 9.x (9.0 or later; tested with 9.11.1) |
| SLF4J | 1.7.26 | 2.0.20 |
| Log4j 2 | not supported | 2.26.1 |
| Log4j 1 | 1.2.17 | removed |
| TestNG | 6.14.3 | 7.5.1 |
| JUnit 4 | 4.13.1 | 4.13.2 |

### Build and release

- The documentation has its own source in `docs/pages`, for a site with one copy per minor version (#240). Its Java
  samples are tests, so CI compiles and runs each one.
- Every pull request runs on GitHub Actions on JDK 8 to 27, with a leg that denies reflective final-field writes, legs
  on JDK 17 and 27 without the `--add-opens` flags the build gives its own tests (#194), and a check that fails on an
  API break against the last release, except in packages named `internal` (#222). A leg on Windows also reads classes
  and jars from a network share, by its UNC path and mounted as a drive (#247).
- A test fails when one of OpenPojo's components, validation, identity or the core they share, uses another's
  `internal` packages, except for a short list of uses that names both types (#208).
- Every pull request gets a code report comment at the bottom on each push, with the earlier ones hidden as outdated:
  coverage of the lines it changes and of each changed file, and line and branch coverage against `master` (#224).
  Coverage merges the test runs of every JDK leg, so code tested only on some JDKs counts. Pull requests from forks
  get the comment too. The same comment shows code metrics against `master`: size and cyclomatic complexity,
  duplication (PMD CPD) and PMD's findings, each listed with a link to its line (#225). On `master`, CI also uploads
  PMD's findings to GitHub code scanning, which opens, tracks and closes them as alerts; pull requests never do.
- Any PMD finding in `src/main/java` fails `./mvnw verify`, locally and on every CI leg, with PMD's default rules
  (#243). The 17 findings `master` had are fixed without changing behaviour. A finding that is wrong is suppressed
  where it occurs with `@SuppressWarnings("PMD.<Rule>")` and a comment saying why. A pull request that adds a finding
  now fails, and the build log names it; the code report comment is not posted for a failed quality leg.
- Code repeated for 100 tokens or more in `src/main/java` fails `./mvnw verify` too, found by PMD's copy-paste detector,
  CPD (#242). Of the 4 duplicates `master` had, the 3 among the queue generators now share one internal class, without
  changing behaviour. The one between `Log4J2Logger` and `SLF4JLogger` stays, with `SLF4JLogger`'s copy between
  `CPD-OFF` and `CPD-ON` comments.
- PIT mutation testing (#228): a nightly workflow runs PIT on every class of `master` when it changed that day and
  uploads the report to the Stryker Dashboard, whose score the README badge shows. `scripts/pit.sh` runs PIT locally and
  opens its report; `scripts/pit.sh changed` mutates only the classes a branch changes.
- A pull request fails when PIT scores the lines it adds or changes under 98% in line coverage, mutation coverage or
  test strength (#241). The new Mutation testing check, on JDK 21, names each mutant no test killed and each line no
  test runs, with a link to it, and the code report comment lists them too. A class or method no test can check is
  listed with its reason in `.github/pit-exceptions.txt`. The nightly run on `master` now fails when one of the three
  numbers drops under its floor.
- The build fails if any dependency, test ones included, needs a JDK newer than 8, and Dependabot proposes security
  updates within that limit (#171, #255).
- A pull request that adds or updates a dependency to a version with a known vulnerability of moderate severity or
  higher fails its dependency review check, the workflows pin every action to a commit SHA, and OpenSSF Scorecard
  reports on the repository's supply-chain security (#255).
- CodeQL scans the Java sources and the workflows on every push to `master`, on every pull request and weekly, from a
  workflow of this repository, so that a pull request from a fork is scanned too and can be merged (#407).
- Releases are published to Maven Central through the Central Portal from a `openpojo-<version>` tag.
- Each release's jars carry a build provenance attestation (#256): `gh attestation verify <jar> -R OpenPojo/openpojo`
  checks that a jar was built on GitHub by this repository's workflow. The release job runs only after a maintainer
  approves it.
- What 1.0.0 puts on Maven Central (#303): the main, sources and Javadoc jars each hold the licence and a `NOTICE`
  under `META-INF`. The Javadoc jar leaves out the packages named `internal`. The POM names the release's tag and
  https://openpojo.com, and lists `log4j-api`, the part of Log4j 2 that OpenPojo uses, as its optional Log4j
  dependency. It also carries `project.build.outputTimestamp`, set at each release: every entry in the jars is dated
  with it, so the same POM built twice on the same system and JDK gives the same jars byte for byte.
- Releases from 1.0.0 on are signed with a new key, `7B09 0EEC 4DE8 5535 638A  14CF 4990 9E3C 45BD CE8D`; 0.8.11 to
  0.9.1 were signed with `23D1 81EA 25F5 0820 10AC  D475 874E 8DCF CBE9 B32B`. A build that pins the signing key
  needs the new one. "Verifying a download", in the README and on the site, has the commands (#303).

### Upgrading from 0.9.1

1. **Log4j 1**: if you called `LoggerFactory.setActiveLogger(Log4JLogger.class)`, switch to `Log4J2Logger`, or to
   `SLF4JLogger` with `slf4j-reload4j` to keep a Log4j 1.2 configuration. Without either, OpenPojo logs through
   `java.util.logging`.
2. **ASM**: if your tests validate abstract classes, or classes with fields of an abstract type, move
   `org.ow2.asm:asm` from 5.x–7.x to 9.x. A run that passed on 0.9.1 with the warning "ASM not loaded" now fails
   without ASM 9: add ASM 9.x, leave abstract classes out with `FilterNonConcrete`, or register a `RandomGenerator`
   for the abstract field type. With an ASM newer than 7.1, such as 8 or 9, 0.9.1 skipped them too; with ASM 9 they
   are tested now, and can fail on what the testers find.
   Any ASM 9 will do for them (#384). Only `withAccessorsCheckedByBytecode()` needs an ASM that reads the class files
   of the Java release your classes are compiled for (#296): 9.1 or later for Java 17, 9.5 for Java 21, 9.8 for
   Java 25, 9.10 for Java 27. With an older one it fails with `Cannot open [...] with ASM [...]`.
3. **Getters on final fields**: a `GetterTester` failure on a final field means the getter does not return what the
   constructor stored; one that names the constructor with the most parameters is on the second instance the getter
   is now read on. Fix the getter, or exclude the class.
4. **JVM flags**: drop any `--add-opens` you added only to keep OpenPojo from failing on `java.time` or similar JDK
   fields. Keep them for JDK types you validate directly, where `NoInaccessibleFieldsRule` shows which fields OpenPojo
   still cannot reach. On JDK 16 and later, also keep them for a field or constructor argument of a JDK class OpenPojo
   cannot construct, listed under
   [A type OpenPojo can't make](https://openpojo.com/1.0/guides/newer-jdks/#a-type-openpojo-cant-make), unless you
   register a generator for it, and for a JDK-internal type such as the Kerberos ones, which only the flag reaches
   (#205).
5. **Implementing `PojoClass` or `PojoField` yourself**: nothing to do. The new methods are default methods.
6. **Several violations in one run**: the validator's error lists every violation (#179). A test that checks the exact
   message of a run with more than one violation, or relies on validation stopping at the first failing class, needs
   updating, or build the validator with `stopAtFirstViolation()` to keep 0.9.1's behaviour. A run with a single
   violation throws that violation itself, of the type 0.9.1 threw. With two or more the error is one
   `AssertionError`, also where 0.9.1 threw the first as a `ReflectionException`, a `BusinessException` or an
   exception of your own rule; each such exception is a suppressed exception of it.
7. **Accessors named after the field**: `GetterTester` and `SetterTester` now test a method named like its field,
   `size()` or `name(..)`, in a class with no `getSize()` or `setName(..)` (#122, #201). If one fails because it is not
   that field's accessor, such as a `size()` that returns `items.size()`, rename it, build the validator with
   `withAccessorsCheckedByBytecode()` to pass over it (this needs ASM 9), or leave the field out with
   `new GetterTester("size")` or `new SetterTester("name")`. `GetterMustExistRule` and `SetterMustExistRule` count
   them too: a class with only `name()` and `name(..)` passes both, where 0.9.1 said a getter and a setter were
   missing.
8. **Running a tester again for other values**: a test that runs a tester on the same class several times to try more
   random values now gets the same values each time (#203). Start from a new `ValidatorBuilder.create()` for each
   try instead, or loop over seeds with
   `ValidatorBuilder.create().with(tester).withSeed(seed).build().validate(pojoClass)`.
9. **Seeing the class path scan**: `JavaClassPathClassLoader` logs each jar it reads, and each entry it skips, at DEBUG
   instead of INFO and WARN (#129). To see them, set the logger
   `com.openpojo.reflection.internal.packageloader.JavaClassPathClassLoader` to DEBUG.
10. **Recompiling callers of `PojoClassFactory`**: `getPojoClasses`, `getPojoClassesRecursively` and
    `enumerateClassesByExtendingType` now take `PojoClassFilter...` in place of one `PojoClassFilter` (#114). Your
    source compiles as it is, but code compiled against 0.9.1 that calls one of them, yours or a library's, fails with
    `NoSuchMethodError` until it is recompiled. To silence javac's warning on a bare `null` filter, drop the `null`.
11. **Classes moved to `internal` packages**: code that imports a class listed under "Removed" as moved no longer
    compiles or links (#208). Use what the list names instead, not the class in its new package, which any release may
    change. The loggers named after these classes are renamed with them, so a logging setting that names one needs the
    new name:

    | Logger in 0.9.1, below `com.openpojo` | Now |
    |---|---|
    | `validation.impl.DefaultValidator` | `validation.internal.DefaultValidator` |
    | `reflection.impl.PojoMethodFactory` | `reflection.internal.impl.PojoMethodFactory` |
    | `reflection.service.impl.DefaultPojoClassLookupService` | `reflection.internal.packageloader.UnloadableClasses` |
    | `reflection.java.bytecode.ByteCodeFactory` and `asm.ASMService` | the same below `reflection.internal.bytecode` |
    | the classes in `reflection.java.packageloader` and its `env` and `impl` packages | the same names in `reflection.internal.packageloader` |
    | `random.service.impl.RandomGeneratorAdapter` | `random.internal.service.RandomGeneratorAdapter` |

    A setting on `com.openpojo`, or on `com.openpojo.reflection`, `random` or `validation`, still covers them.
12. **Accessors that passed by chance**: `GetterTester` and `SetterTester` test each accessor with two values that
    differ (#293). A `boolean`, `Boolean` or two-constant enum accessor that does not store or return what it is given
    passed about half of 0.9.1's runs and fails on every run now, also where the build was green before. Fix it, or
    leave the field out with `new GetterTester("field")` or `new SetterTester("field")`. Leave out as well a field
    whose getter caches something made from the field: both values are tested on the same instance. A setter that
    may be called only once, or that only switches a flag one way, passes as before: a second value it refuses is
    tried on a new instance (#427). A static field is the exception, since a new instance shares it: leave the field
    out if such a setter fails. A final field is not written: its getter is read on two instances, whose values
    can be the same, so a wrong getter of a final `boolean` can still pass a run.
13. **Runs that validated nothing**: a package run whose package and filters select no class fails with "No classes
    to validate", and a run in which no rule or tester ran on any class, as on an empty list, a `package-info` alone
    or an interface with testers only, fails with "No classes were validated" (#295); 0.9.1 passed them. Correct the
    package name or the filters, use `validateRecursively` when the classes are in sub-packages, and keep interfaces
    and enums out of a run that has only testers. If you validate one class at a time, add `FilterSyntheticClasses`
    to the filters that choose the classes: a class the compiler makes, such as `Order$1`, is a run of its own there.
14. **Classes that cannot be loaded**: a package run that fails with `has classes that cannot be loaded` was passing
    without those classes (#294). Each line names a class and why the JVM does not load it, most often a type that is
    missing: put that type's library on the test class path. Code that checked `PojoClassFactory.getPojoClass(..)`,
    `getSuperClass()` or `getEnclosingClass()` for null catches a `ReflectionException` instead. An `equals` or
    `hashCode` through `BusinessIdentity` that throws `NoClassDefFoundError` has a class, or a parent, with a field of
    a type that is absent at run time: put that type's library on the application's class path.
15. **Constructors with the same number of parameters**: a class with several was made through whichever the JVM
    listed first, so it could pass one run and fail the next; now it is made through the same one on every run
    (#297, the order is under "Fixed"). A random value of a class is made through a constructor that takes the class
    itself, such as a copy constructor or a `Folder(Folder parent)`, only when no other can be called (#319). If the
    one used throws on random values, as a `Money(String)` that parses its argument does, the class fails on every
    run: leave it out of the run, and register a `RandomGenerator` for it where it is the type of a field or a
    constructor argument.
16. **Deprecated types**: javac warns where your code names a type that 1.0.0 deprecates, such as `Affirm`,
    `ValidationHelper`, `ServiceRegistrar` or one of the built-in generators (#301). They keep working until 2.0, which
    removes them; "Deprecated" above says what to use instead of each, and what a build that fails on warnings has to
    do.
17. **Java 8**: 1.0.0 needs Java 8 or later to run; 0.9.1 was compiled for Java 5. Run your tests on JDK 8 or later.
18. **Module name**: on the module path OpenPojo is the module `com.openpojo`, named in the jar's manifest; 0.9.1 was
    `openpojo`, a name the JDK took from the jar's file name. `requires openpojo;` fails with
    `module not found: openpojo`, or at start with `Module openpojo not found` when the module was not recompiled.
    `opens .. to openpojo;` or a flag ending in `=openpojo` opens nothing: javac warns of the directive and the JVM of
    the flag, and a module that was not recompiled gets no warning. The run then fails with
    `OpenPojo cannot make a [...]` or `OpenPojo cannot reach [...]`, which names the flag ending in `=com.openpojo`.
    Write `com.openpojo` in each.
19. **Business keys that ignore case**: the hash code of a `@BusinessKey(caseSensitive = false)` text differs from
    0.9.1's where the text has one of 24 characters, among them `İ`, `ı`, `µ`, `ſ` and `ς`, or a `Σ` that ends a word
    (#281). A default locale with case rules of its own has another set: in a Turkish or Azerbaijani one `I` changed and
    `İ` did not. Elsewhere `İstanbul`, as an object's only key, hashed to -643199988 and hashes to 709137665, as
    `istanbul` does. Other text, `Straße` included, hashes as it did. If you stored hash codes, or sent them to another
    JVM, compute them again. A case-insensitive key that holds text equals only text now. `"5"` and the `Integer` 5, in
    a field of type `Object`, were equal when the text was asked and not when the number was; now they are not (#285).
20. **Signing key**: 1.0.0 is signed with a new key, `7B09 0EEC 4DE8 5535 638A  14CF 4990 9E3C 45BD CE8D`. A build that
    pins the key of its dependencies, as Gradle's dependency verification and `pgpverify-maven-plugin` can, fails
    until it trusts this one. "Verifying a download", in the README and on the site, has both keys and the commands.
21. **A final business key the shortest constructor leaves null**: 0.9.1 wrote a random value into such a key by
    reflection. 1.0.0 never writes a final field: when the key is one `BusinessIdentity` requires, it makes a random
    value of the type through its constructor with the most parameters (#426). If a run fails with
    `OpenPojo cannot make a [...] with its business keys set`, on a class that holds the type in a `Set`, a `List`
    or a plain field, or on the type itself under `ToStringTester` or `SerializableTester`, that constructor does not
    set the key, or does not take random values: write a `RandomGenerator` that makes the type, and give it to the
    validator with `withRandomGenerator(..)`.
