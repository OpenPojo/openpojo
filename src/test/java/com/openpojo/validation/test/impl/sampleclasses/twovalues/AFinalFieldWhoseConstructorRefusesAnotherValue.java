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

package com.openpojo.validation.test.impl.sampleclasses.twovalues;

/**
 * A final field assigned from the constructor argument. Once its getter has run, the constructor refuses every value
 * but the one the getter returned, so no instance with another value can be built. The refusals are counted.
 */
public final class AFinalFieldWhoseConstructorRefusesAnotherValue {
  private static Integer valueTheGetterReturned;
  private static int valuesRefused;
  private final int value;

  public AFinalFieldWhoseConstructorRefusesAnotherValue(int value) {
    if (valueTheGetterReturned != null && valueTheGetterReturned != value) {
      valuesRefused++;
      throw new IllegalArgumentException("value must be " + valueTheGetterReturned);
    }
    this.value = value;
  }

  public int getValue() {
    valueTheGetterReturned = value;
    return value;
  }

  public static void startAccepting() {
    valueTheGetterReturned = null;
    valuesRefused = 0;
  }

  public static int countValuesRefused() {
    return valuesRefused;
  }
}
