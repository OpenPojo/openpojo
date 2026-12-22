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

package com.openpojo.validation.test.impl.sampleclasses.equality;

/**
 * A final field assigned from the constructor argument until an instance has been compared: every instance built
 * after that holds the count of the one compared first, so no argument gives another. The instances built from
 * another argument since then are counted.
 */
public final class ACountThatStopsVaryingOnceCompared {
  private static Integer countComparedFirst;
  private static int otherArgumentsTriedSince;
  private final int count;

  public ACountThatStopsVaryingOnceCompared(int count) {
    if (countComparedFirst == null) {
      this.count = count;
    } else {
      if (count != countComparedFirst)
        otherArgumentsTriedSince++;
      this.count = countComparedFirst;
    }
  }

  @Override
  public boolean equals(Object other) {
    if (countComparedFirst == null)
      countComparedFirst = count;
    return other instanceof ACountThatStopsVaryingOnceCompared
        && count == ((ACountThatStopsVaryingOnceCompared) other).count;
  }

  @Override
  public int hashCode() {
    return count;
  }

  public static void startVarying() {
    countComparedFirst = null;
    otherArgumentsTriedSince = 0;
  }

  public static int countOtherArgumentsTriedSinceTheFirstCompare() {
    return otherArgumentsTriedSince;
  }
}
