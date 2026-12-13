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

package com.openpojo.validation.utils;

import java.util.ArrayList;
import java.util.List;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.Violations;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.exception.ValidationException;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.DefaultValuesNullTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.sampleclasses.Bad_AGetterAndSetterClass;
import com.openpojo.validation.test.impl.sampleclasses.Good_AGetterAndSetterClass;
import com.openpojo.validation.utils.sample.ANonNullDefault;
import com.openpojo.validation.utils.sample.ASetterThatRefusesItsValue;
import org.junit.Assert;
import org.junit.Test;

public class ValidationSeedTest {
  private final RecordingTester recorder = new RecordingTester();
  private final Validator validator = ValidatorBuilder.create().with(recorder).build();

  @Test
  public void aClassGetsTheSameValuesEveryTimeItIsValidated() {
    List<Long> first = valuesFor(Good_AGetterAndSetterClass.class);
    RandomFactory.getRandomValue(String.class);
    valuesFor(Bad_AGetterAndSetterClass.class);

    Assert.assertEquals(first, valuesFor(Good_AGetterAndSetterClass.class));
  }

  @Test
  public void eachClassGetsItsOwnValues() {
    Assert.assertNotEquals(valuesFor(Good_AGetterAndSetterClass.class), valuesFor(Bad_AGetterAndSetterClass.class));
  }

  @Test
  public void theValuesOfAClassComeFromTheSeedAndItsName() {
    List<Long> validated = valuesFor(Good_AGetterAndSetterClass.class);

    RandomSource.reseed(Good_AGetterAndSetterClass.class.getName());
    List<Long> expected = new ArrayList<Long>();
    for (int i = 0; i < RecordingTester.COUNT; i++)
      expected.add(RandomFactory.getRandomValue(Long.class));

    Assert.assertEquals(expected, validated);
  }

  @Test
  public void anExceptionFromTheClassUnderTestNamesTheSeed() {
    Validator setterValidator = ValidatorBuilder.create().with(new SetterTester()).build();
    try {
      setterValidator.validate(PojoClassFactory.getPojoClass(ASetterThatRefusesItsValue.class));
    } catch (RuntimeException failure) {
      assertNamesTheSeed(failure);
      return;
    }
    Assert.fail("The setter's exception should have failed validation");
  }

  @Test
  public void aFailureOfATesterThatDoesNotNameTheSeedIsGivenIt() {
    Validator failingValidator = ValidatorBuilder.create().with(new Tester() {
      public void run(PojoClass pojoClass) {
        Affirm.fail("A tester of your own failed");
      }
    }).build();
    try {
      failingValidator.validate(PojoClassFactory.getPojoClass(Good_AGetterAndSetterClass.class));
    } catch (AssertionError failure) {
      assertNamesTheSeed(failure);
      return;
    }
    Assert.fail("The tester should have failed validation");
  }

  @Test
  public void anErrorFromATesterNamesTheSeed() {
    Validator failingValidator = ValidatorBuilder.create().with(new Tester() {
      public void run(PojoClass pojoClass) {
        throw new StackOverflowError("A cycle in the class under test");
      }
    }).build();
    try {
      failingValidator.validate(PojoClassFactory.getPojoClass(Good_AGetterAndSetterClass.class));
    } catch (StackOverflowError failure) {
      assertNamesTheSeed(failure);
      return;
    }
    Assert.fail("The tester should have failed validation");
  }

  @Test
  public void aSingleFailureATesterReportsItselfNamesTheSeed() {
    Validator validator = ValidatorBuilder.create().with(new DefaultValuesNullTester()).build();
    try {
      validator.validate(PojoClassFactory.getPojoClass(ANonNullDefault.class));
    } catch (AssertionError failure) {
      assertNamesTheSeed(failure);
      return;
    }
    Assert.fail("The non-null default should have failed validation");
  }

  @Test
  public void aMessageATesterReportsNamesTheSeed() {
    Validator validator = ValidatorBuilder.create().with(new Tester() {
      public void run(PojoClass pojoClass) {
        Violations.run(this, pojoClass);
      }

      public void run(PojoClass pojoClass, Violations violations) {
        violations.add("A tester of your own found a violation");
      }
    }).build();
    try {
      validator.validate(PojoClassFactory.getPojoClass(Good_AGetterAndSetterClass.class));
    } catch (AssertionError failure) {
      Assert.assertEquals("A tester of your own found a violation (random values from " + RandomSource.getRerunFlag()
          + ")", failure.getMessage());
      return;
    }
    Assert.fail("The tester should have failed validation");
  }

  @Test
  public void aFailureThatNamesTheSeedIsNotGivenItTwice() {
    Validator getterValidator = ValidatorBuilder.create().with(new GetterTester()).build();
    try {
      getterValidator.validate(PojoClassFactory.getPojoClass(Bad_AGetterAndSetterClass.class));
    } catch (AssertionError failure) {
      for (Throwable violation : failure.getSuppressed()) {
        Assert.assertNotEquals("Random values from " + RandomSource.getRerunFlag(), violation.getMessage());
        Assert.assertEquals(0, violation.getSuppressed().length);
      }
      return;
    }
    Assert.fail("The getter should have failed validation");
  }

  private static void assertNamesTheSeed(Throwable failure) {
    Throwable[] suppressed = failure.getSuppressed();
    Assert.assertEquals(1, suppressed.length);
    Assert.assertEquals("Random values from " + RandomSource.getRerunFlag(), suppressed[0].getMessage());
    Assert.assertEquals(ValidationException.class, suppressed[0].getClass());
    Assert.assertEquals(0, suppressed[0].getStackTrace().length);
  }

  private List<Long> valuesFor(Class<?> clazz) {
    validator.validate(PojoClassFactory.getPojoClass(clazz));
    return recorder.values;
  }

  private static class RecordingTester implements Tester {
    private static final int COUNT = 4;
    private List<Long> values;

    public void run(PojoClass pojoClass) {
      values = new ArrayList<Long>();
      for (int i = 0; i < COUNT; i++)
        values.add(RandomFactory.getRandomValue(Long.class));
    }
  }
}
