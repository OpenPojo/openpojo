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

import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Test;

public class FiltersTest {
  private final Validator validator = ValidatorBuilder.create()
      .with(new GetterMustExistRule(), new SetterMustExistRule())
      .with(new GetterTester(), new SetterTester())
      .build();

  @Test
  public void filtersChooseTheClasses() {
    // --8<-- [start:filters]
    validator.validateRecursively("com.example.tutorial",          // and every package below it
        new FilterPackageInfo(),                                   // not package-info
        pojoClass -> !pojoClass.getName().endsWith("Test"),        // not the tests
        pojoClass -> !pojoClass.getPackage().getName().endsWith("mistakes"),  // not the broken examples
        pojoClass -> !pojoClass.getPackage().getName().endsWith("shipping")); // tested with its own generator
    // --8<-- [end:filters]
  }
}
