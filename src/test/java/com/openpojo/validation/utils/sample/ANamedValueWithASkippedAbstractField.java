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
 * Equal by name; its final field of abstract type is only set through the two-argument constructor, so a tester that
 * skips that field needs no generated subclass.
 */
public class ANamedValueWithASkippedAbstractField {
  private final String name;
  private final AnAbstractPerson person;

  public ANamedValueWithASkippedAbstractField(String name) {
    this(name, null);
  }

  public ANamedValueWithASkippedAbstractField(String name, AnAbstractPerson person) {
    this.name = name;
    this.person = person;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof ANamedValueWithASkippedAbstractField
        && name.equals(((ANamedValueWithASkippedAbstractField) other).name);
  }

  @Override
  public int hashCode() {
    return name.hashCode();
  }
}
