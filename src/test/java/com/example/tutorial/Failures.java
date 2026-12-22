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

import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import org.junit.Assert;

/**
 * Runs a validation that must fail, and gives its message to the test that quotes it on a page.
 */
final class Failures {
  private Failures() {
  }

  static String of(Validator validator, Class<?> type) {
    try {
      validator.validate(PojoClassFactory.getPojoClass(type));
    } catch (AssertionError | RuntimeException failure) {
      return failure.getMessage();
    }
    Assert.fail(type + " passed");
    return null;
  }

  static void assertContains(String message, String... parts) {
    for (String part : parts)
      Assert.assertTrue("[" + part + "] not in: " + message, message.contains(part));
  }
}
