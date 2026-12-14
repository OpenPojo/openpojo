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
 * equals throws when the counts differ.
 */
public class EqualsThrowsWhenCountDiffers {
  private int count;
  private String name;

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof EqualsThrowsWhenCountDiffers))
      return false;
    EqualsThrowsWhenCountDiffers that = (EqualsThrowsWhenCountDiffers) other;
    if (count != that.count)
      throw new IllegalStateException("counts differ");
    return String.valueOf(name).equals(String.valueOf(that.name));
  }

  @Override
  public int hashCode() {
    return String.valueOf(name).hashCode();
  }
}
