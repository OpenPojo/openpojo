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
 * a is assigned by the two-argument constructor and b by the one-argument one, so both cannot be varied through
 * the same constructor.
 */
public final class FinalFieldsAssignedByDifferentConstructors {
  private final String a;
  private final Long b;

  public FinalFieldsAssignedByDifferentConstructors(String a, Integer ignored) {
    this.a = a;
    this.b = 0L;
  }

  public FinalFieldsAssignedByDifferentConstructors(Long b) {
    this.a = "fixed";
    this.b = b;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof FinalFieldsAssignedByDifferentConstructors))
      return false;
    FinalFieldsAssignedByDifferentConstructors that = (FinalFieldsAssignedByDifferentConstructors) other;
    return a.equals(that.a) && b.equals(that.b);
  }

  @Override
  public int hashCode() {
    return a.hashCode() * 31 + b.hashCode();
  }
}
