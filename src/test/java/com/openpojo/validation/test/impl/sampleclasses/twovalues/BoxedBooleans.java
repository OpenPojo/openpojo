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
 * Accessors of Boolean fields. The type has two values, so one random value matches a wrong accessor about
 * half the time. Each nested class names its one defect; the Correct ones have none.
 */
public final class BoxedBooleans {

  public static class EmptySetter {
    private Boolean value;

    public Boolean getValue() {
      return value;
    }

    public void setValue(Boolean value) {
    }
  }

  public static class EmptySetterOfASetField {
    private Boolean value = Boolean.TRUE;

    public Boolean getValue() {
      return value;
    }

    public void setValue(Boolean value) {
    }
  }

  public static class ConstantSetter {
    private Boolean value;

    public Boolean getValue() {
      return value;
    }

    public void setValue(Boolean value) {
      this.value = Boolean.TRUE;
    }
  }

  public static class ConstantGetter {
    private Boolean value;

    public Boolean getValue() {
      return Boolean.TRUE;
    }

    public void setValue(Boolean value) {
      this.value = value;
    }
  }

  public static class SwappedAccessors {
    private Boolean first;
    private Boolean second;

    public Boolean getFirst() {
      return second;
    }

    public void setFirst(Boolean first) {
      this.second = first;
    }

    public Boolean getSecond() {
      return first;
    }

    public void setSecond(Boolean second) {
      this.first = second;
    }
  }

  public static final class ConstantGetterOfAFinalField {
    private final Boolean value;

    public ConstantGetterOfAFinalField(Boolean value) {
      this.value = value;
    }

    public Boolean getValue() {
      return Boolean.TRUE;
    }
  }

  public static final class GetterOfAnotherFinalField {
    private final Boolean first;
    private final Boolean second;

    public GetterOfAnotherFinalField(Boolean first, Boolean second) {
      this.first = first;
      this.second = second;
    }

    public Boolean getFirst() {
      return second;
    }

    public Boolean getSecond() {
      return second;
    }
  }

  public static final class WitherIgnoringItsArgument {
    private final Boolean value;

    public WitherIgnoringItsArgument(Boolean value) {
      this.value = value;
    }

    public Boolean getValue() {
      return value;
    }

    public WitherIgnoringItsArgument withValue(Boolean value) {
      return new WitherIgnoringItsArgument(this.value);
    }
  }

  public static class Correct {
    private Boolean value;
    private Boolean set = Boolean.TRUE;

    public Boolean getValue() {
      return value;
    }

    public void setValue(Boolean value) {
      this.value = value;
    }

    public Boolean getSet() {
      return set;
    }

    public void setSet(Boolean set) {
      this.set = set;
    }
  }

  public static final class CorrectWither {
    private final Boolean value;

    public CorrectWither(Boolean value) {
      this.value = value;
    }

    public Boolean getValue() {
      return value;
    }

    public CorrectWither withValue(Boolean value) {
      return new CorrectWither(value);
    }
  }

  private BoxedBooleans() {
  }
}
