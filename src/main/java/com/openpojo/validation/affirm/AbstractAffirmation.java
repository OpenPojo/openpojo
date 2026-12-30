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

package com.openpojo.validation.affirm;

import java.lang.reflect.Array;

import com.openpojo.log.utils.MessageFormatter;

/**
 * @author oshoukry
 * @deprecated In a test, use your test framework's own assertions; in a rule or tester, report through
 *     {@code Violations.add(..)}. Removed in 2.0.
 */
@Deprecated
public abstract class AbstractAffirmation implements Affirmation {

  public void affirmArrayEquals(String message, Object expected, Object actual) {
    if (actual != null && !isArray(actual)) {
      fail(MessageFormatter.format("{0} expected <{1}> but was <{2}>", message, expected, actual));
    }

    Integer expectedLength = Array.getLength(expected);
    affirmEquals(message + " : Arrays are not the same length", expectedLength, actual == null ? null : Array.getLength(actual));

    for (int i = 0; i < expectedLength; i++) {
      Object expectedArrayElement = Array.get(expected, i);
      Object actualArrayElement = Array.get(actual, i);
      try {
        affirmEquals(message, expectedArrayElement, actualArrayElement);
      } catch (AssertionError ae) {
        fail("Array element mismatch value at index [" + i + "] :" + ae.getMessage());
      }
    }
  }

  public boolean isArray(Object object) {
    return object != null && object.getClass().isArray();
  }

  public boolean objectPointersAreTheSame(Object expected, Object actual) {
    return (expected == null && actual == null) || (expected == actual);
  }
}
