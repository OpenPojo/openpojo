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

/**
 * label is built from number, and the constructor takes no String.
 */
public final class DerivesALabelFromANumber {
  private final int number;
  private final String label;

  public DerivesALabelFromANumber(int number) {
    this.number = number;
    this.label = "#" + number;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof DerivesALabelFromANumber))
      return false;
    DerivesALabelFromANumber that = (DerivesALabelFromANumber) other;
    return number == that.number && label.equals(that.label);
  }

  @Override
  public int hashCode() {
    return number;
  }
}
