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

import com.example.tutorial.shop.Customer;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.filters.FilterNonConcrete;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Test;

/**
 * The samples of docs/pages/upgrading.md.
 */
public class UpgradingTest {
  private final Validator validator = ValidatorBuilder.create().with(new GetterTester()).build();

  @Test
  public void leaveAbstractClassesOut() {
    // --8<-- [start:concrete]
    validator.validate("com.example.tutorial.shop", new FilterPackageInfo(), new FilterNonConcrete());
    // --8<-- [end:concrete]
  }

  @Test
  public void stopAtTheFirstViolation() {
    // --8<-- [start:first]
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new GetterTester())
        .stopAtFirstViolation()
        .build();
    // --8<-- [end:first]
    validator.validate("com.example.tutorial.shop", new FilterPackageInfo());
  }

  @Test
  public void leaveAFieldOut() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Customer.class);
    // --8<-- [start:accessors]
    Validator byBytecode = ValidatorBuilder.create()
        .with(new GetterTester())
        .withAccessorsCheckedByBytecode() // passes over a size() that never reads the field size; needs ASM 9
        .build();

    Validator withoutSize = ValidatorBuilder.create()
        .with(new GetterTester("size")) // leaves the field out
        .build();
    // --8<-- [end:accessors]
    byBytecode.validate(pojoClass);
    withoutSize.validate(pojoClass);
  }

  @Test
  public void tryOtherRandomValues() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Customer.class);
    // --8<-- [start:seeds]
    for (long seed = 1; seed <= 5; seed++)
      ValidatorBuilder.create()
          .with(new GetterTester(), new SetterTester())
          .withSeed(seed)
          .build()
          .validate(pojoClass);
    // --8<-- [end:seeds]
  }
}
