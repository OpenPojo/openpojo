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

import com.example.newerjdks.FileTimeRandomGenerator;
import com.example.cheatsheet.Account;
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
 * The samples of docs/pages/reference/cheat-sheet.md that no other page shows.
 */
public class CheatSheetTest {
  @Test
  public void configureOneValidator() {
    // --8<-- [start:configure]
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .withFieldPrefix("m")                              // mName is matched with getName() and setName(..)
        .withGetterPrefix("has")                           // hasExtensions() is the getter of extensions
        .withSetterPrefix("with")                          // withName(..) is the setter of name
        .withRandomGenerator(new FileTimeRandomGenerator()) // makes values OpenPojo can't make on its own
        .withSeed(42)                                      // the same random values on every run
        .withAccessorsCheckedByBytecode()                  // a size() that never reads the field size isn't its getter
        .stopAtFirstViolation()                            // fail at the first problem instead of reporting all
        .build();
    // --8<-- [end:configure]
    validator.validate(PojoClassFactory.getPojoClass(Account.class));
  }

  @Test
  public void accountNeedsEachPrefix() {
    assertFails(builder().withGetterPrefix("has").withSetterPrefix("with"), "no field prefix m");
    assertFails(builder().withFieldPrefix("m").withSetterPrefix("with"), "no getter prefix has");
    assertFails(builder().withFieldPrefix("m").withGetterPrefix("has"), "no setter prefix with");
  }

  private static ValidatorBuilder builder() {
    return ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .withRandomGenerator(new FileTimeRandomGenerator());
  }

  private static void assertFails(ValidatorBuilder builder, String without) {
    try {
      builder.build().validate(PojoClassFactory.getPojoClass(Account.class));
    } catch (AssertionError expected) {
      return;
    }
    Assert.fail("Account passed with " + without);
  }
}
