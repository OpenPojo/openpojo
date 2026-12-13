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
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.Bad_AGetterAndSetterClass;
import com.openpojo.validation.test.impl.sampleclasses.Good_AGetterAndSetterClass;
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
