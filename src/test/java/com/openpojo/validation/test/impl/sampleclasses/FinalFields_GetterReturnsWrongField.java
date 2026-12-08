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

package com.openpojo.validation.test.impl.sampleclasses;

/**
 * The no-argument constructor leaves both fields null, so a getter test on that instance alone cannot see that
 * getFirst() returns the wrong field.
 */
public class FinalFields_GetterReturnsWrongField {
  private final String first;
  private final String second;

  public FinalFields_GetterReturnsWrongField() {
    this(null, null);
  }

  public FinalFields_GetterReturnsWrongField(String first, String second) {
    this.first = first;
    this.second = second;
  }

  public String getFirst() {
    return second;
  }

  public String getSecond() {
    return second;
  }
}
