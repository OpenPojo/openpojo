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
 * Accessors of two-constant enum fields. The type has two values, so one random value matches a wrong accessor about
 * half the time. Each nested class names its one defect; the Correct ones have none.
 */
public final class TwoConstantEnums {

  public static class EmptySetter {
    private Switch value;

    public Switch getValue() {
      return value;
    }

    public void setValue(Switch value) {
    }
  }

  public static class EmptySetterOfASetField {
    private Switch value = Switch.ON;

    public Switch getValue() {
      return value;
    }

    public void setValue(Switch value) {
    }
  }

  public static class ConstantSetter {
    private Switch value;

    public Switch getValue() {
      return value;
    }

    public void setValue(Switch value) {
      this.value = Switch.ON;
    }
  }

  public static class ConstantGetter {
    private Switch value;

    public Switch getValue() {
      return Switch.ON;
    }

    public void setValue(Switch value) {
      this.value = value;
    }
  }

  public static class SwappedAccessors {
    private Switch first;
    private Switch second;

    public Switch getFirst() {
      return second;
    }

    public void setFirst(Switch first) {
      this.second = first;
    }

    public Switch getSecond() {
      return first;
    }

    public void setSecond(Switch second) {
      this.first = second;
    }
  }

  public static final class ConstantGetterOfAFinalField {
    private final Switch value;

    public ConstantGetterOfAFinalField(Switch value) {
      this.value = value;
    }

    public Switch getValue() {
      return Switch.ON;
    }
  }

  public static final class GetterOfAnotherFinalField {
    private final Switch first;
    private final Switch second;

    public GetterOfAnotherFinalField(Switch first, Switch second) {
      this.first = first;
      this.second = second;
    }

    public Switch getFirst() {
      return second;
    }

    public Switch getSecond() {
      return second;
    }
  }

  public static final class WitherIgnoringItsArgument {
    private final Switch value;

    public WitherIgnoringItsArgument(Switch value) {
      this.value = value;
    }

    public Switch getValue() {
      return value;
    }

    public WitherIgnoringItsArgument withValue(Switch value) {
      return new WitherIgnoringItsArgument(this.value);
    }
  }

  public static class Correct {
    private Switch value;
    private Switch set = Switch.ON;

    public Switch getValue() {
      return value;
    }

    public void setValue(Switch value) {
      this.value = value;
    }

    public Switch getSet() {
      return set;
    }

    public void setSet(Switch set) {
      this.set = set;
    }
  }

  public static final class CorrectWither {
    private final Switch value;

    public CorrectWither(Switch value) {
      this.value = value;
    }

    public Switch getValue() {
      return value;
    }

    public CorrectWither withValue(Switch value) {
      return new CorrectWither(value);
    }
  }

  private TwoConstantEnums() {
  }
}
