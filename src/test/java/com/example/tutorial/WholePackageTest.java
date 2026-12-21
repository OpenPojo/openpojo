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

// --8<-- [start:test]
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

public class WholePackageTest {
  private static final String SHOP = "com.example.tutorial.shop";

  // --8<-- [start:core]
  private final Validator validator = ValidatorBuilder.create()
      .with(new GetterMustExistRule(), new SetterMustExistRule())
      .with(new GetterTester(), new SetterTester())
      .build();

  @Test
  public void everyClassInTheShopIsAWellFormedPojo() {
    validator.validate(SHOP, new FilterPackageInfo());
  }
  // --8<-- [end:core]

  @Test
  public void theShopHasFourClasses() {
    Assert.assertEquals(4, PojoClassFactory.getPojoClasses(SHOP, new FilterPackageInfo()).size());
  }
}
// --8<-- [end:test]

class WholePackageFilters {
  void filters(Validator validator) {
    // --8<-- [start:filters]
    validator.validateRecursively("com.example.tutorial",          // and every package below it
        new FilterPackageInfo(),                                   // not package-info
        pojoClass -> !pojoClass.getName().endsWith("Test"),        // not the tests
        pojoClass -> !pojoClass.getPackage().getName().endsWith("mistakes"));
    // --8<-- [end:filters]
  }
}
