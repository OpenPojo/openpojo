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
 * The constructor assigns address, whose random values all have their fields left null.
 */
public final class HoldsAFinalNestedBean {
  private final AnAddress address;
  private final String name;

  public HoldsAFinalNestedBean(AnAddress address, String name) {
    this.address = address;
    this.name = name;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof HoldsAFinalNestedBean))
      return false;
    HoldsAFinalNestedBean that = (HoldsAFinalNestedBean) other;
    return String.valueOf(address).equals(String.valueOf(that.address))
        && String.valueOf(name).equals(String.valueOf(that.name));
  }

  @Override
  public int hashCode() {
    return String.valueOf(name).hashCode();
  }
}
