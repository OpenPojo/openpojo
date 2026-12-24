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

import java.util.ArrayList;
import java.util.List;

/**
 * Records which of its two constructors made each instance, until {@link #reset()}. The copy constructor has the
 * fewest parameters.
 */
public class AValueWithACopyConstructorShorterThanTheOther {
  private static final List<String> MADE_BY = new ArrayList<String>();

  private String name;
  private int weight;

  public AValueWithACopyConstructorShorterThanTheOther(AValueWithACopyConstructorShorterThanTheOther other) {
    MADE_BY.add("copy");
    this.name = other.name;
    this.weight = other.weight;
  }

  public AValueWithACopyConstructorShorterThanTheOther(String name, int weight) {
    MADE_BY.add("(String, int)");
    this.name = name;
    this.weight = weight;
  }

  public static void reset() {
    MADE_BY.clear();
  }

  public static List<String> madeBy() {
    return new ArrayList<String>(MADE_BY);
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof AValueWithACopyConstructorShorterThanTheOther))
      return false;
    AValueWithACopyConstructorShorterThanTheOther that = (AValueWithACopyConstructorShorterThanTheOther) other;
    return weight == that.weight && (name == null ? that.name == null : name.equals(that.name));
  }

  @Override
  public int hashCode() {
    return 31 * weight + (name == null ? 0 : name.hashCode());
  }
}
