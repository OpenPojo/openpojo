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

import com.example.equality.BrokenMoney;
import com.example.equality.Money;
import com.example.equality.Route;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.EqualsAndHashCodeMatchRule;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * The samples of docs/pages/equals-and-hashcode.md.
 */
public class EqualsAndHashCodeTest {
  // --8<-- [start:test]
  @Test
  public void equalsAndHashCodeAgree() {
    ValidatorBuilder.create()
        .with(new EqualsAndHashCodeTester())
        .build()
        .validate("com.example.tutorial.shop", new FilterPackageInfo());
  }
  // --8<-- [end:test]

  @Test
  public void strictPassesWhenEveryFieldTakesPart() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Money.class);
    // --8<-- [start:strict]
    ValidatorBuilder.create()
        .with(new EqualsAndHashCodeTester().strict())
        .build()
        .validate(pojoClass);
    // --8<-- [end:strict]
  }

  @Test
  public void aFieldCanBeLeftAlone() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Route.class);
    // --8<-- [start:skip]
    ValidatorBuilder.create()
        .with(new EqualsAndHashCodeTester("cachedHash").strict())
        .build()
        .validate(pojoClass);
    // --8<-- [end:skip]
  }

  @Test
  public void aCachedHashThatIsNotNamedFails() {
    assertFails(new EqualsAndHashCodeTester(), Route.class, "name it in the tester's constructor");
  }

  @Test
  public void reportsAHashCodeThatUsesMoreThanEquals() {
    assertFails(new EqualsAndHashCodeTester(), BrokenMoney.class,
        "hashCode() changed with field [currency], which equals() ignores");
  }

  @Test
  public void aRuleChecksThatBothExist() {
    // --8<-- [start:rule]
    ValidatorBuilder.create()
        .with(new EqualsAndHashCodeMatchRule())
        .with(new EqualsAndHashCodeTester())
        .build()
        .validate("com.example.tutorial.shop", new FilterPackageInfo());
    // --8<-- [end:rule]
  }

  private static void assertFails(EqualsAndHashCodeTester tester, Class<?> type, String expected) {
    try {
      ValidatorBuilder.create().with(tester).build().validate(PojoClassFactory.getPojoClass(type));
    } catch (AssertionError failure) {
      Assert.assertTrue(failure.getMessage(), failure.getMessage().contains(expected));
      return;
    }
    Assert.fail(type + " passed");
  }
}
