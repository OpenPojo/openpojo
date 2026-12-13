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
 * Its tested final field is bound through the one-argument constructor; the other final field has no getter, so no
 * tester needs it bound.
 */
public class ANamedWithAFinalFieldWithoutGetter {
  private final String name;
  @SuppressWarnings("unused")
  private final int internalCounter;

  public ANamedWithAFinalFieldWithoutGetter(String name) {
    this.name = name;
    this.internalCounter = 0;
  }

  public ANamedWithAFinalFieldWithoutGetter(String name, AnAbstractPerson ignored) {
    this(name);
  }

  public String getName() {
    return name;
  }
}
