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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Records which of its two constructors made each instance, until {@link #reset()}. They are declared in the reverse
 * of the order OpenPojo lists them in.
 */
public class AValueWithConstructorsOfOneLength {
  private static final List<String> MADE_BY = new ArrayList<String>();

  private Object value;

  public AValueWithConstructorsOfOneLength(BigDecimal amount) {
    MADE_BY.add("(BigDecimal)");
    this.value = amount;
  }

  public AValueWithConstructorsOfOneLength(String text) {
    MADE_BY.add("(String)");
    this.value = text;
  }

  public static void reset() {
    MADE_BY.clear();
  }

  public static List<String> madeBy() {
    return new ArrayList<String>(MADE_BY);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AValueWithConstructorsOfOneLength
        && value.equals(((AValueWithConstructorsOfOneLength) other).value);
  }

  @Override
  public int hashCode() {
    return value.hashCode();
  }
}
