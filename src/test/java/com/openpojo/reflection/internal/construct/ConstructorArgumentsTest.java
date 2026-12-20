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

package com.openpojo.reflection.internal.construct;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

public class ConstructorArgumentsTest {

  @Test
  public void eachParameterGetsARandomValueOfItsType() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(TwoArguments.class);
    PojoMethod constructor = pojoClass.getPojoConstructors().get(0);

    Object[] arguments = ConstructorArguments.random(pojoClass, constructor);

    Assert.assertEquals(2, arguments.length);
    Assert.assertTrue(arguments[0] instanceof String);
    Assert.assertTrue(arguments[1] instanceof Integer);
  }

  @Test
  public void aValueThatCannotBeMadeNamesTheClassAndTheConstructor() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(TakesUnbuildable.class);
    PojoMethod constructor = pojoClass.getPojoConstructors().get(0);

    try {
      ConstructorArguments.random(pojoClass, constructor);
      Assert.fail("Expected ReflectionException");
    } catch (ReflectionException e) {
      Assert.assertEquals("Failed to create parameters to pass to constructor for class ["
          + TakesUnbuildable.class.getName() + "] using constructor [" + constructor + "]", e.getMessage());
      Throwable cause = e.getCause();
      while (cause != null && !(cause instanceof IllegalStateException))
        cause = cause.getCause();
      Assert.assertNotNull("Expected the constructor's IllegalStateException among the causes of " + e, cause);
      Assert.assertEquals(Unbuildable.MESSAGE, cause.getMessage());
    }
  }

  @Test
  public void aConstructorWhoseParametersCannotBeReadIsNamedToo() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(TwoArguments.class);
    final IllegalStateException cause = new IllegalStateException("no parameters");
    PojoMethod constructor = (PojoMethod) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[] { PojoMethod.class }, new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) {
            if (method.getName().equals("toString"))
              return "stub constructor";
            throw cause;
          }
        });

    try {
      ConstructorArguments.random(pojoClass, constructor);
      Assert.fail("Expected ReflectionException");
    } catch (ReflectionException e) {
      Assert.assertEquals("Failed to create parameters to pass to constructor for class ["
          + TwoArguments.class.getName() + "] using constructor [stub constructor]", e.getMessage());
      Assert.assertSame(cause, e.getCause());
    }
  }

  @SuppressWarnings("unused")
  private static final class TakesUnbuildable {
    private TakesUnbuildable(Unbuildable unbuildable) {
    }
  }

  private static final class Unbuildable {
    private static final String MESSAGE = "Unbuildable refuses every instance";

    private Unbuildable() {
      throw new IllegalStateException(MESSAGE);
    }
  }

  @SuppressWarnings("unused")
  private static final class TwoArguments {
    private TwoArguments(String name, int count) {
    }
  }
}
