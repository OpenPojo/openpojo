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
 * A final field assigned from the constructor argument until its getter has run: every instance built after that
 * holds the value the getter returned, so no instance with another value can be built. Those instances are counted.
 */
public final class AFinalFieldThatStopsVarying {
  private static Integer valueTheGetterReturned;
  private static int instancesBuiltSince;
  private final int value;

  public AFinalFieldThatStopsVarying(int value) {
    if (valueTheGetterReturned == null) {
      this.value = value;
    } else {
      this.value = valueTheGetterReturned;
      instancesBuiltSince++;
    }
  }

  public int getValue() {
    valueTheGetterReturned = value;
    return value;
  }

  public static void startVarying() {
    valueTheGetterReturned = null;
    instancesBuiltSince = 0;
  }

  public static int countInstancesBuiltSinceTheGetterRan() {
    return instancesBuiltSince;
  }
}
