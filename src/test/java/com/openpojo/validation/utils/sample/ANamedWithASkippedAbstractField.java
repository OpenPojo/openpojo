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
 * Its final field of abstract type is only set through the two-argument constructor; a tester that skips that field
 * needs no generated subclass.
 */
public class ANamedWithASkippedAbstractField {
  private final String name;
  private final AnAbstractPerson person;

  public ANamedWithASkippedAbstractField(String name) {
    this(name, null);
  }

  public ANamedWithASkippedAbstractField(String name, AnAbstractPerson person) {
    this.name = name;
    this.person = person;
  }

  public String getName() {
    return name;
  }

  public AnAbstractPerson getPerson() {
    return person;
  }
}
