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
 * Passes its parent's final id through super(id), and adds a final radius.
 */
public final class ACircle extends AShape {
  private final double radius;

  public ACircle(String id, double radius) {
    super(id);
    this.radius = radius;
  }

  @Override
  public boolean equals(Object other) {
    return super.equals(other) && Double.compare(radius, ((ACircle) other).radius) == 0;
  }

  @Override
  public int hashCode() {
    return super.hashCode() * 31 + Double.valueOf(radius).hashCode();
  }
}
