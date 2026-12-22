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
package com.example.tutorial.shipping;

// --8<-- [start:class]
public final class TrackingNumber {
  private final String value;

  public TrackingNumber(String value) {
    if (value == null || !value.matches("[A-Z]{2}\\d{9}[A-Z]{2}"))
      throw new IllegalArgumentException("not a tracking number: " + value);
    this.value = value;
  }

  public String getValue() {
    return value;
  }
}
// --8<-- [end:class]
