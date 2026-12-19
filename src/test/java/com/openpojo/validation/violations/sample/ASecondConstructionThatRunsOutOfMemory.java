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

package com.openpojo.validation.violations.sample;

/**
 * The first instance is built; building the second, such as the equal copy EqualsAndHashCodeTester makes, runs out of
 * memory, wrapped in a RuntimeException if asked. Call {@link #reset(boolean)} before and after using it.
 */
public class ASecondConstructionThatRunsOutOfMemory {
  public static final OutOfMemoryError FATAL = new OutOfMemoryError("pretend the second construction ran the heap out");
  private static int constructed;
  private static boolean wrapped;

  private final String a;

  public ASecondConstructionThatRunsOutOfMemory(String a) {
    if (++constructed == 2 && wrapped)
      throw new RuntimeException(FATAL);
    if (constructed == 2)
      throw FATAL;
    this.a = a;
  }

  /**
   * @param wrapOutOfMemory true to throw the error wrapped in a RuntimeException.
   */
  public static void reset(boolean wrapOutOfMemory) {
    constructed = 0;
    wrapped = wrapOutOfMemory;
  }

  public String getA() {
    return a;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof ASecondConstructionThatRunsOutOfMemory
        && String.valueOf(a).equals(String.valueOf(((ASecondConstructionThatRunsOutOfMemory) other).a));
  }

  @Override
  public int hashCode() {
    return String.valueOf(a).hashCode();
  }
}
