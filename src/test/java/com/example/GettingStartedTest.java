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

package com.example;

import com.example.shop.Customer;
// --8<-- [start:imports]
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;
// --8<-- [end:imports]

/**
 * The samples of docs/pages/getting-started.md.
 */
public class GettingStartedTest {
  // --8<-- [start:test]
  private static final String PACKAGE = "com.example.shop";

  private final Validator validator = ValidatorBuilder.create()
      .with(new GetterMustExistRule(), new SetterMustExistRule()) // rules check the structure
      .with(new GetterTester(), new SetterTester())               // testers check the behaviour
      .build();

  @Test
  public void pojosAreWellFormed() {
    validator.validate(PACKAGE, new FilterPackageInfo());
  }
  // --8<-- [end:test]

  // --8<-- [start:count]
  @Test
  public void noClassWasAddedOrRemovedUnnoticed() {
    List<PojoClass> classes = PojoClassFactory.getPojoClasses(PACKAGE, new FilterPackageInfo());
    Assert.assertEquals(2, classes.size());
  }
  // --8<-- [end:count]

  @Test
  public void canLeaveTestClassesOut() {
    // --8<-- [start:filter]
    validator.validateRecursively("com.example.shop",
        new FilterPackageInfo(),
        pojoClass -> !pojoClass.getName().endsWith("Test"));
    // --8<-- [end:filter]
  }

  @Test
  public void canValidateOneClass() {
    // --8<-- [start:one]
    validator.validate(PojoClassFactory.getPojoClass(Customer.class));
    // --8<-- [end:one]
  }

  @Test
  public void reportsEveryViolation() {
    try {
      validator.validate("com.example.broken", new FilterPackageInfo());
    } catch (AssertionError expected) {
      String report = expected.getMessage();
      Assert.assertTrue(report, report.startsWith("2 violations in 1 class:\ncom.example.broken.Customer\n"));
      Assert.assertTrue(report, report.contains("Customer.email") && report.contains("is missing a getter"));
      Assert.assertTrue(report, report.contains("Setter test failed, non equal value for field"));
      Assert.assertTrue(report, report.contains("-Dopenpojo.random.seed="));
      return;
    }
    Assert.fail("com.example.broken.Customer passed");
  }
}
