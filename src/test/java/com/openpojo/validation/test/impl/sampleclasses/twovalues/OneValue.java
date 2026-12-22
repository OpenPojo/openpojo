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

package com.openpojo.validation.test.impl.sampleclasses.twovalues;

/**
 * Correct accessors of fields whose type has one value.
 */
public final class OneValue {

  public static class Correct {
    private Sole value;
    private Sole set = Sole.ONLY;

    public Sole getValue() {
      return value;
    }

    public void setValue(Sole value) {
      this.value = value;
    }

    public Sole getSet() {
      return set;
    }

    public void setSet(Sole set) {
      this.set = set;
    }
  }

  /**
   * Accessors that refuse null, which is no second value of the type.
   */
  public static class RefusingNull {
    private Sole value = Sole.ONLY;

    public Sole getValue() {
      if (value == null)
        throw new IllegalStateException("value is null");
      return value;
    }

    public void setValue(Sole value) {
      if (value == null)
        throw new IllegalArgumentException("value must not be null");
      this.value = value;
    }
  }

  public static final class CorrectFinal {
    private final Sole value;

    public CorrectFinal(Sole value) {
      this.value = value;
    }

    public Sole getValue() {
      return value;
    }

    public CorrectFinal withValue(Sole value) {
      return new CorrectFinal(value);
    }
  }

  private OneValue() {
  }
}
