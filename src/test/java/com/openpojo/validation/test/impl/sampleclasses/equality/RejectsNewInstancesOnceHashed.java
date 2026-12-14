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
 * Its constructor rejects every new instance once any instance has been hashed, until {@link #reset()}.
 */
public final class RejectsNewInstancesOnceHashed {
  private static boolean hashed;
  private final String name;

  public RejectsNewInstancesOnceHashed(String name) {
    if (hashed)
      throw new IllegalStateException("no new instances once hashed");
    this.name = name;
  }

  public static void reset() {
    hashed = false;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof RejectsNewInstancesOnceHashed && name.equals(((RejectsNewInstancesOnceHashed) other).name);
  }

  @Override
  public int hashCode() {
    hashed = true;
    return name.hashCode();
  }
}
