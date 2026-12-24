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

package com.openpojo.reflection.construct.sampleclasses;

/**
 * Records which of its two constructors made it. Both take one parameter, and a String fits both:
 * {@code java.lang.Object} is before {@code java.lang.String} by name.
 */
public class AWiderConstructorAmongConstructorsOfOneLength {
  private final String madeBy;

  public AWiderConstructorAmongConstructorsOfOneLength(final String text) {
    this.madeBy = "(String)";
  }

  public AWiderConstructorAmongConstructorsOfOneLength(final Object source) {
    this.madeBy = "(Object)";
  }

  public String getMadeBy() {
    return madeBy;
  }
}
