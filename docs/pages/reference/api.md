# API

The classes you'll use, each linked to its Javadoc. The [full Javadoc](../apidocs/index.html) is part of this site, for this
version; its header leads back here.

| To | Use |
|---|---|
| Build a validator | [`ValidatorBuilder`](../apidocs/com/openpojo/validation/ValidatorBuilder.html), which builds a [`Validator`](../apidocs/com/openpojo/validation/Validator.html) |
| Get a class or a package's classes | [`PojoClassFactory`](../apidocs/com/openpojo/reflection/impl/PojoClassFactory.html) |
| Choose classes | [`PojoClassFilter`](../apidocs/com/openpojo/reflection/PojoClassFilter.html) and the [filters](../apidocs/com/openpojo/reflection/filters/package-summary.html) |
| Check how a class is built | the [rules](../apidocs/com/openpojo/validation/rule/impl/package-summary.html) |
| Check what a class does | the [testers](../apidocs/com/openpojo/validation/test/impl/package-summary.html) |
| Write your own | [`Rule`](../apidocs/com/openpojo/validation/rule/Rule.html), [`Tester`](../apidocs/com/openpojo/validation/test/Tester.html) and [`Violations`](../apidocs/com/openpojo/validation/Violations.html) |
| Look inside a class | [`PojoClass`](../apidocs/com/openpojo/reflection/PojoClass.html) and [`PojoField`](../apidocs/com/openpojo/reflection/PojoField.html) |
| Make random values | [`RandomGenerator`](../apidocs/com/openpojo/random/RandomGenerator.html), [`RandomFactory`](../apidocs/com/openpojo/random/RandomFactory.html) and [`RandomSource`](../apidocs/com/openpojo/random/RandomSource.html) |
| Give a class its identity | [`@BusinessKey`](../apidocs/com/openpojo/business/annotation/BusinessKey.html) and [`BusinessIdentity`](../apidocs/com/openpojo/business/BusinessIdentity.html) |

Packages named `internal` aren't API, and aren't in the Javadoc: any release may change them.
