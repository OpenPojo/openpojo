/*
 * Copyright (c) 2010-2026 Osman Shoukry
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied.
 *
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.tutorial;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.filters.FilterChain;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.reflection.filters.FilterSyntheticClasses;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * A package that holds what a real one does beside its POJOs: a test with a class nested in it, two hand-written
 * builders, a builder as Lombok generates it and a JPA metamodel class.
 */
public class RealPackageTest {
  private static final String BILLING = "com.example.billing";
  private static final PojoClassFilter NOT_TESTS = pojoClass -> !pojoClass.getName().matches(".*Test(\\$.*)?");
  private static final PojoClassFilter NOT_BUILDERS = pojoClass -> !pojoClass.getName().endsWith("Builder");
  private static final PojoClassFilter NOT_METAMODEL = pojoClass -> !pojoClass.getName().endsWith("_");

  private final Validator validator = ValidatorBuilder.create()
      .with(new GetterMustExistRule(), new SetterMustExistRule())
      .with(new GetterTester(), new SetterTester())
      .build();

  @Test
  public void theCallThePageShowsPassesAndValidatesTheFivePojos() {
    Set<String> validated = new TreeSet<String>();
    for (PojoClass pojoClass : validatedAsThePageShows())
      validated.add(pojoClass.getClazz().getSimpleName());

    Assert.assertEquals("[Address, Customer, Invoice, Order, Payment]", validated.toString());
  }

  /**
   * javac gives the package a synthetic class, {@code Invoice$1}, for {@code Invoice}'s private constructor when it
   * compiles for a Java before 11, as this build does; the validator skips one with a warning. Another compiler or
   * a later target adds none.
   */
  @Test
  public void theSyntheticFilterLeavesOutTheClassTheCompilerAdds() {
    for (PojoClass pojoClass : PojoClassFactory.getPojoClasses(BILLING))
      if (pojoClass.isSynthetic())
        Assert.assertEquals(BILLING + ".Invoice$1", pojoClass.getName());

    for (PojoClass pojoClass : PojoClassFactory.getPojoClasses(BILLING, new FilterSyntheticClasses()))
      Assert.assertFalse(pojoClass.getName() + " is synthetic", pojoClass.isSynthetic());
  }

  @Test
  public void withoutTheNameFiltersTheRunFailsOnTheTestTheBuildersAndTheMetamodelClass() {
    String message = failure();

    Failures.assertContains(message, " violations in 6 classes", BILLING + ".CustomerTest\n",
        BILLING + ".CustomerTest$Sample\n", BILLING + ".AddressBuilder\n", BILLING + ".Invoice$Builder\n",
        BILLING + ".Payment$PaymentBuilder\n", BILLING + ".Order_\n");
    assertEveryViolationIsAMissingGetterOrSetter(message);
  }

  @Test
  public void withoutTheTestsFilterTheRunFailsOnTheTestAndTheClassNestedInIt() {
    String message = failure(NOT_BUILDERS, NOT_METAMODEL);

    Failures.assertContains(message, " violations in 2 classes", BILLING + ".CustomerTest\n",
        BILLING + ".CustomerTest$Sample\n");
    assertEveryViolationIsAMissingGetterOrSetter(message);
  }

  @Test
  public void aFilterOnTheEndOfTheNameLeavesTheClassNestedInTheTestIn() {
    String message = failure(pojoClass -> !pojoClass.getName().endsWith("Test"), NOT_BUILDERS, NOT_METAMODEL);

    Failures.assertContains(message, " violations in 1 class", BILLING + ".CustomerTest$Sample\n");
    assertEveryViolationIsAMissingGetterOrSetter(message);
  }

  @Test
  public void withoutTheBuildersFilterTheRunFailsOnTheThreeBuilders() {
    String message = failure(NOT_TESTS, NOT_METAMODEL);

    Failures.assertContains(message, " violations in 3 classes", BILLING + ".AddressBuilder\n",
        BILLING + ".Invoice$Builder\n", BILLING + ".Payment$PaymentBuilder\n");
    assertEveryViolationIsAMissingGetterOrSetter(message);
  }

  @Test
  public void withoutTheMetamodelFilterTheRunFailsOnTheMetamodelClass() {
    String message = failure(NOT_TESTS, NOT_BUILDERS);

    Failures.assertContains(message, " violations in 1 class", BILLING + ".Order_\n");
    assertEveryViolationIsAMissingGetterOrSetter(message);
  }

  private static void assertEveryViolationIsAMissingGetterOrSetter(String message) {
    int violations = 0;
    for (String line : message.split("\n"))
      if (line.startsWith("  - ")) {
        violations++;
        Assert.assertTrue("not a missing getter or setter: " + line,
            line.endsWith("is missing a getter") || line.endsWith("is missing a setter"));
      }
    Assert.assertTrue("no violation listed in: " + message, violations > 0);
  }

  /**
   * The page shows the call; the tests need what it returns, the classes it validated.
   */
  private List<PojoClass> validatedAsThePageShows() {
    return
    // --8<-- [start:filters]
    validator.validate("com.example.billing",
        new FilterPackageInfo(),
        new FilterSyntheticClasses(),                                 // classes the compiler adds, such as Invoice$1
        pojoClass -> !pojoClass.getName().matches(".*Test(\\$.*)?"),  // the package's tests, and classes nested in them
        pojoClass -> !pojoClass.getName().endsWith("Builder"),        // builders, Lombok's too
        pojoClass -> !pojoClass.getName().endsWith("_"));             // JPA metamodel classes, such as Order_
    // --8<-- [end:filters]
  }

  private String failure(PojoClassFilter... filters) {
    try {
      validator.validate(BILLING, new FilterSyntheticClasses(), new FilterChain(filters));
    } catch (AssertionError failure) {
      return failure.getMessage();
    }
    Assert.fail(BILLING + " passed with " + filters.length + " filters");
    return null;
  }
}
