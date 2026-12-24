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
 * Records which of its two constructors made it. The copy constructor has the fewest parameters, and fails when it
 * is given null.
 */
public abstract class AnAbstractClassWithACopyConstructorShorterThanTheOther {
  private final String madeBy;
  private final String name;
  private final int weight;

  public AnAbstractClassWithACopyConstructorShorterThanTheOther(
      final AnAbstractClassWithACopyConstructorShorterThanTheOther other) {
    this.madeBy = "copy of " + other.madeBy;
    this.name = other.name;
    this.weight = other.weight;
  }

  public AnAbstractClassWithACopyConstructorShorterThanTheOther(final String name, final int weight) {
    this.madeBy = "(String, int)";
    this.name = name;
    this.weight = weight;
  }

  public String getMadeBy() {
    return madeBy;
  }

  public String getName() {
    return name;
  }

  public int getWeight() {
    return weight;
  }

  public abstract String getSomething();
}
