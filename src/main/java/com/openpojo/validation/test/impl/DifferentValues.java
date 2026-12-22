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

package com.openpojo.validation.test.impl;

import java.util.Arrays;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.Parameterizable;

/**
 * Values that differ, which the testers need to tell an accessor, equals() or hashCode() that uses a field from one
 * that does not.
 */
final class DifferentValues {
  static final int ATTEMPTS = 20;
  /**
   * Ends the log line and the failure of the second value tested on an instance, where an accessor that holds for
   * one call only fails: a setter that may be called once, a getter that returns what it kept from the first call.
   */
  static final String SECOND_ON_THE_SAME_INSTANCE = ", the second value tested on the same instance";

  /**
   * @return a random value not equal to current, never null, or null when none was found.
   */
  static Object randomOtherThan(final Parameterizable type, final Object current) {
    for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
      final Object candidate = RandomFactory.getRandomValue(type);
      if (candidate != null && !areEqual(candidate, current))
        return candidate;
    }
    return null;
  }

  static boolean areEqual(final Object first, final Object second) {
    if (first == second)
      return true;
    if (first == null || second == null)
      return false;
    try {
      return Arrays.deepEquals(new Object[] { first }, new Object[] { second });
    } catch (RuntimeException e) {
      return false;
    }
  }

  private DifferentValues() {
    throw new UnsupportedOperationException(DifferentValues.class.getName() + " should not be constructed!");
  }
}
