/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.random.impl;

import com.openpojo.random.RandomGenerator;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;

/**
 * @author oshoukry
 */
public class CommonCode {
  /**
   * How many times to draw for a value different from the first. A generator over a small set of values repeats one by
   * chance: Boolean, the smallest, has 2, and fifty draws all equal to the first come up about once in 10^15 (#245).
   */
  static final int DRAWS_FOR_A_DIFFERENT_VALUE = 50;

  /**
   * Utility method to assist with testing all non-Primitive classes. Fails when every one of
   * {@link #DRAWS_FOR_A_DIFFERENT_VALUE} draws equals the first value.
   *
   * @param type
   *     The class type to test.
   */
  public static void testDoGenerateForClass(final RandomGenerator randomGenerator, final Class<?> type) {
    Object object = randomGenerator.doGenerate(type);

    Affirm.affirmNotNull(String.format("Request to registered type [%s] must return non-null value!!", type), object);
    affirmIsInstance(randomGenerator, type, object);

    Object anotherObject = randomGenerator.doGenerate(type);
    for (int draws = 1; object.equals(anotherObject) && draws < DRAWS_FOR_A_DIFFERENT_VALUE; draws++)
      anotherObject = randomGenerator.doGenerate(type);

    Affirm.affirmFalse(String.format("[%s] generating the same values for type=[%s]", randomGenerator, type),
        object.equals(anotherObject));
    affirmIsInstance(randomGenerator, type, anotherObject);
  }

  private static void affirmIsInstance(RandomGenerator randomGenerator, Class<?> type, Object value) {
    Affirm.affirmTrue(String.format("Failed to get the requested type=[%s] from [%s] received=[%s] instead", type,
        randomGenerator, value), type.isInstance(value));
  }

  public static void testGetType(final RandomGenerator randomGenerator, final Class<?> type, final int expectedCount) {
    Assert.assertEquals(String.format("[%s] added/removed Types?", randomGenerator), expectedCount,
        randomGenerator.getTypes().size());
    Assert.assertTrue(String.format("[%s] doesn't report responsibility for [%s]?!!", randomGenerator.getClass(), type),
        randomGenerator.getTypes().contains(type));
  }
}
