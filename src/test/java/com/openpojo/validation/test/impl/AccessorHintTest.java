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

import static org.hamcrest.CoreMatchers.containsString;
import static org.junit.Assert.assertThat;

public class AccessorHintTest {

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

  private static PojoField fieldThatFailsEveryCall() {
    return (PojoField) Proxy.newProxyInstance(PojoField.class.getClassLoader(), new Class<?>[] { PojoField.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) {
            throw new IllegalStateException("cannot tell " + method.getName());
          }
        });
  }
}
