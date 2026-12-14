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
 * kind's type has a single value, so no instance can differ in it.
 */
public class AFieldWithOneValue {
  public enum OnlyKind {
    ONLY
  }

  private OnlyKind kind;
  private String name;

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof AFieldWithOneValue))
      return false;
    AFieldWithOneValue that = (AFieldWithOneValue) other;
    return kind == that.kind && String.valueOf(name).equals(String.valueOf(that.name));
  }

  @Override
  public int hashCode() {
    return String.valueOf(name).hashCode();
  }
}
