/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

package com.openpojo.validation.test.impl;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoDispatchingHashCodeAndEquals;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoNotDispatchingEquals;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoNotDispatchingHashCode;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoThatKeepsItsFirstHashCode;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoWhoseEqualsIsAlwaysTrue;
import org.junit.Assert;
import org.junit.Test;

public class BusinessIdentityTesterTest {
  private static final int SEEDS = 16;

  private Class<?>[] failClasses = new Class<?>[] { ABusinessPojoNotDispatchingHashCode.class, ABusinessPojoNotDispatchingEquals.class };
  private Class<?>[] passClasses = new Class<?>[] { ABusinessPojoDispatchingHashCodeAndEquals.class };
  private Tester test = new BusinessIdentityTester();

  @Test
  public void testEvaluate() {
    CommonCode.shouldPassTesterValidation(test, passClasses);
    CommonCode.shouldFailTesterValidation(test, failClasses);
  }

  /**
   * The tester has BusinessIdentity answer equal and then not equal, or the other way round by the seed. An equals
   * that always answers true agrees with one of the two, so both must be checked to fail it for every seed.
   */
  @Test
  public void anEqualsThatAlwaysAnswersTrueFailsForEverySeed() {
    assertFailsOnEverySeed(ABusinessPojoWhoseEqualsIsAlwaysTrue.class, "not dispatching 'equals()' calls");
  }

  /**
   * The tester has BusinessIdentity answer one hash code and then another. A hashCode that keeps its first answer
   * agrees with the first, so the second must be another value and must be checked too.
   */
  @Test
  public void aHashCodeThatKeepsItsFirstAnswerFailsForEverySeed() {
    assertFailsOnEverySeed(ABusinessPojoThatKeepsItsFirstHashCode.class, "not dispatching 'hashCode()' calls");
  }

  private static void assertFailsOnEverySeed(Class<?> clazz, String failure) {
    final PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);
    for (long seed = 1; seed <= SEEDS; seed++) {
      try {
        ValidatorBuilder.create().with(new BusinessIdentityTester()).withSeed(seed).build().validate(pojoClass);
      } catch (AssertionError expected) {
        Assert.assertTrue(expected.getMessage(), expected.getMessage().contains(failure));
        continue;
      }
      Assert.fail("BusinessIdentityTester passed " + clazz.getSimpleName() + " with seed " + seed);
    }
  }
}
