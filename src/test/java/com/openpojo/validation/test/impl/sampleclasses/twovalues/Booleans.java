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
 * Accessors of boolean fields. The type has two values, so one random value matches a wrong accessor about
 * half the time. Each nested class names its one defect; the Correct ones have none.
 */
public final class Booleans {

  public static class EmptySetter {
    private boolean value;

    public boolean isValue() {
      return value;
    }

    public void setValue(boolean value) {
    }
  }

  public static class EmptySetterOfASetField {
    private boolean value = true;

    public boolean isValue() {
      return value;
    }

    public void setValue(boolean value) {
    }
  }

  public static class ConstantSetter {
    private boolean value;

    public boolean isValue() {
      return value;
    }

    public void setValue(boolean value) {
      this.value = true;
    }
  }

  public static class ConstantGetter {
    private boolean value;

    public boolean isValue() {
      return true;
    }

    public void setValue(boolean value) {
      this.value = value;
    }
  }

  public static class SwappedAccessors {
    private boolean first;
    private boolean second;

    public boolean isFirst() {
      return second;
    }

    public void setFirst(boolean first) {
      this.second = first;
    }

    public boolean isSecond() {
      return first;
    }

    public void setSecond(boolean second) {
      this.first = second;
    }
  }

  public static final class ConstantGetterOfAFinalField {
    private final boolean value;

    public ConstantGetterOfAFinalField(boolean value) {
      this.value = value;
    }

    public boolean isValue() {
      return true;
    }
  }

  public static final class GetterOfAnotherFinalField {
    private final boolean first;
    private final boolean second;

    public GetterOfAnotherFinalField(boolean first, boolean second) {
      this.first = first;
      this.second = second;
    }

    public boolean isFirst() {
      return second;
    }

    public boolean isSecond() {
      return second;
    }
  }

  public static final class WitherIgnoringItsArgument {
    private final boolean value;

    public WitherIgnoringItsArgument(boolean value) {
      this.value = value;
    }

    public boolean isValue() {
      return value;
    }

    public WitherIgnoringItsArgument withValue(boolean value) {
      return new WitherIgnoringItsArgument(this.value);
    }
  }

  public static class Correct {
    private boolean value;
    private boolean set = true;

    public boolean isValue() {
      return value;
    }

    public void setValue(boolean value) {
      this.value = value;
    }

    public boolean isSet() {
      return set;
    }

    public void setSet(boolean set) {
      this.set = set;
    }
  }

  public static final class CorrectWither {
    private final boolean value;

    public CorrectWither(boolean value) {
      this.value = value;
    }

    public boolean isValue() {
      return value;
    }

    public CorrectWither withValue(boolean value) {
      return new CorrectWither(value);
    }
  }

  private Booleans() {
  }
}
