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

import com.example.tutorial.mistakes.Address;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Test;

public class ReadingFailuresTest {
  private final Validator validator = ValidatorBuilder.create()
      .with(new GetterMustExistRule(), new SetterMustExistRule())
      .with(new GetterTester(), new SetterTester())
      .build();

  @Test
  public void aCopyPasteBugFails() {
    String message = Failures.of(validator, Address.class);
    System.out.println("tutorial/reading-failures: " + message);
    Failures.assertContains(message, "Setter test failed, non equal value for field=", "Address.city",
        ": [setCity(..)] changed ", "(random values from ValidatorBuilder.withSeed(");
  }

  @Test
  public void everyProblemIsReportedAtOnce() {
    try {
      seeded(42).validate("com.example.tutorial.mistakes", new FilterPackageInfo());
    } catch (AssertionError expected) {
      System.out.println("tutorial/report: " + expected.getMessage());
      Failures.assertContains(expected.getMessage(), "2 violations in 2 classes:\ncom.example.tutorial.mistakes.");
      return;
    }
    org.junit.Assert.fail("the mistakes passed");
  }

  @Test
  public void aSeedRepeatsTheValues() {
    String first = Failures.of(seeded(42), Address.class);
    Failures.assertContains(first, "ValidatorBuilder.withSeed(42L)");
    org.junit.Assert.assertEquals(first, Failures.of(seeded(42), Address.class));
  }

  @Test
  public void oneValidatorCanHaveItsOwnSeed() {
    // --8<-- [start:seed]
    Validator validator = ValidatorBuilder.create()
        .with(new GetterTester(), new SetterTester())
        .withSeed(-8960357551480358941L) // the same values on every run, whatever ran before
        .build();
    // --8<-- [end:seed]
    Failures.assertContains(Failures.of(validator, Address.class), ": [setCity(..)] changed field [street] to the value"
        + " instead (random values from ValidatorBuilder.withSeed(-8960357551480358941L))", "pYiDRf6");
  }

  private static Validator seeded(long seed) {
    return ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).withSeed(seed).build();
  }
}
