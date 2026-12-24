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

package com.openpojo.validation.test.impl.sampleclasses.copyconstructor;

/**
 * Its copy constructor has the fewest parameters, and fails when it is given null.
 */
public class AValueWithAShorterCopyConstructor {
  private String name;
  private int weight;

  public AValueWithAShorterCopyConstructor(final AValueWithAShorterCopyConstructor other) {
    this.name = other.name;
    this.weight = other.weight;
  }

  public AValueWithAShorterCopyConstructor(final String name, final int weight) {
    this.name = name;
    this.weight = weight;
  }

  public String getName() {
    return name;
  }

  public void setName(final String name) {
    this.name = name;
  }

  public int getWeight() {
    return weight;
  }

  public void setWeight(final int weight) {
    this.weight = weight;
  }
}
