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

package com.openpojo.validation.utils.sample;

/**
 * Its constant final field has a getter but can never hold a constructor argument: neither constructor takes an int.
 */
public class ANamedWithAConstantFinalField {
  private final String name;
  private final int length = 7;

  public ANamedWithAConstantFinalField(String name) {
    this.name = name;
  }

  public ANamedWithAConstantFinalField(String name, AnAbstractPerson ignored) {
    this(name);
  }

  public String getName() {
    return name;
  }

  public int getLength() {
    return length;
  }
}
