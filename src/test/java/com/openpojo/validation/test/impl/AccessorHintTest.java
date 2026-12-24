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

package com.openpojo.validation.test.impl;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import com.openpojo.reflection.PojoField;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.validation.CommonCode.field;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class AccessorHintTest {

  @Test
  public void aGetXHasNoHint() {
    assertThat(AccessorHint.GETTER.hint(field(WrongAccessors.class, "city")), is(""));
  }

  @Test
  public void anIsXHasNoHint() {
    assertThat(AccessorHint.GETTER.hint(field(WrongAccessors.class, "open")), is(""));
  }

  @Test
  public void aSetXHasNoHint() {
    assertThat(AccessorHint.SETTER.hint(field(WrongAccessors.class, "city")), is(""));
  }

  @Test
  public void aGetterNamedAfterItsFieldIsSaidToBeTakenForThat() {
    assertThat(AccessorHint.GETTER.hint(field(WrongAccessors.class, "street")), is(". [street()] is named after the"
        + " field, so it was taken as its getter: if it is not, add getStreet(), or validate with"
        + " ValidatorBuilder.withAccessorsCheckedByBytecode() (it needs ASM 9, org.ow2.asm:asm), which passes over a"
        + " getter that never reads its field; a getter it passes over leaves the field without one, which only"
        + " GetterMustExistRule reports"));
  }

  @Test
  public void aSetterNamedAfterItsFieldIsSaidToBeTakenForThat() {
    assertThat(AccessorHint.SETTER.hint(field(WrongAccessors.class, "street")), is(". [street(..)] is named after the"
        + " field, so it was taken as its setter: if it is not, add setStreet(..), or validate with"
        + " ValidatorBuilder.withAccessorsCheckedByBytecode() (it needs ASM 9, org.ow2.asm:asm), which passes over a"
        + " setter that never writes its field; a setter it passes over leaves the field without one, which only"
        + " SetterMustExistRule reports"));
  }

  @Test
  public void aStaticFinalFieldsGetterNamedAfterItIsSaidToBeReportedByNoRule() {
    assertThat(AccessorHint.GETTER.hint(field(WrongAccessors.class, "limit")), containsString("a getter it passes over"
        + " leaves the field without one, which no rule reports for a static final field"));
  }

  @Test
  public void aHintThatCannotBeWorkedOutLeavesTheFailureAsItIs() {
    try {
      AccessorHint.GETTER.affirmEquals("Getter returned non equal value", fieldThatFailsEveryCall(), "a", "b");
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Getter returned non equal value"));
      return;
    }
    Assert.fail("Unequal values passed");
  }

  /**
   * Every accessor here uses another field than its own: city and open through get, is and set, street and limit
   * through methods named after them.
   */
  private static final class WrongAccessors {
    private static final Integer limit = Integer.valueOf(3);
    private String street;
    private String city;
    private boolean open;
    private boolean locked;

    public static Integer limit() {
      return Integer.valueOf(4);
    }

    public String street() {
      return city;
    }

    public void street(String street) {
      this.city = street;
    }

    public String getCity() {
      return street;
    }

    public void setCity(String city) {
      this.street = city;
    }

    public boolean isOpen() {
      return locked;
    }
  }

  @Test
  public void whatHappenedComesBeforeTheHint() {
    try {
      AccessorHint.SETTER.affirmEquals("Setter test failed", field(WrongAccessors.class, "street"), "a", "b",
          () -> ": what happened");
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Setter test failed: what happened. [street(..)] is named"
          + " after the field"));
      return;
    }
    Assert.fail("Unequal values passed");
  }

  @Test
  public void whatHappenedIsNotWorkedOutForEqualValues() {
    AccessorHint.SETTER.affirmEquals("Setter test failed", field(WrongAccessors.class, "street"), "a", "a", () -> {
      throw new IllegalStateException("worked out for equal values");
    });
  }

  @Test
  public void whatHappenedThatCannotBeWorkedOutLeavesTheFailureAsItIs() {
    try {
      AccessorHint.SETTER.affirmEquals("Setter test failed", field(WrongAccessors.class, "city"), "a", "b", () -> {
        throw new IllegalStateException("cannot tell");
      });
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Setter test failed (random values from"));
      return;
    }
    Assert.fail("Unequal values passed");
  }

  private static PojoField fieldThatFailsEveryCall() {
    return (PojoField) Proxy.newProxyInstance(PojoField.class.getClassLoader(), new Class<?>[] { PojoField.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) {
            throw new IllegalStateException("cannot tell " + method.getName());
          }
        });
  }
}
