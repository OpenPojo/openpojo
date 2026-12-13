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

package com.openpojo.reflection;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.List;

import com.openpojo.validation.rule.impl.NoInaccessibleFieldsRule;
import org.junit.Assert;
import org.junit.Test;

/**
 * The defaults a PojoField from outside OpenPojo gets without writing them.
 */
public class PojoFieldDefaultsTest {

  @Test
  public void aFieldFromOutsideOpenPojoIsAccessibleByDefault() {
    Assert.assertTrue(new OutsideField().isAccessible());
  }

  @Test
  public void noInaccessibleFieldsRulePassesAFieldFromOutsideOpenPojo() {
    new NoInaccessibleFieldsRule().evaluate(pojoClassWith(new OutsideField()));
  }

  private static PojoClass pojoClassWith(final PojoField field) {
    return (PojoClass) Proxy.newProxyInstance(PojoFieldDefaultsTest.class.getClassLoader(),
        new Class<?>[] { PojoClass.class }, new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) {
            if (method.getName().equals("getPojoFields"))
              return Collections.singletonList(field);
            if (method.getName().equals("getName"))
              return OutsideField.class.getName();
            if (method.getName().equals("getClazz"))
              return OutsideField.class;
            throw new UnsupportedOperationException(method.getName());
          }
        });
  }

  /**
   * A PojoField written outside OpenPojo: it implements every abstract method and leaves the defaults alone. A Proxy
   * would not do here, because it routes default methods to its handler instead of running them.
   */
  private static final class OutsideField implements PojoField {
    public String getName() {
      return "outside";
    }

    public Object get(Object instance) {
      throw new UnsupportedOperationException();
    }

    public void set(Object instance, Object value) {
      throw new UnsupportedOperationException();
    }

    public boolean hasGetter() {
      throw new UnsupportedOperationException();
    }

    public PojoMethod getGetter() {
      throw new UnsupportedOperationException();
    }

    public Object invokeGetter(Object instance) {
      throw new UnsupportedOperationException();
    }

    public boolean hasSetter() {
      throw new UnsupportedOperationException();
    }

    public PojoMethod getSetter() {
      throw new UnsupportedOperationException();
    }

    public PojoClass getDeclaringPojoClass() {
      throw new UnsupportedOperationException();
    }

    public void invokeSetter(Object instance, Object value) {
      throw new UnsupportedOperationException();
    }

    public boolean isPrimitive() {
      throw new UnsupportedOperationException();
    }

    public boolean isFinal() {
      throw new UnsupportedOperationException();
    }

    public boolean isStatic() {
      throw new UnsupportedOperationException();
    }

    public boolean isTransient() {
      throw new UnsupportedOperationException();
    }

    public boolean isVolatile() {
      throw new UnsupportedOperationException();
    }

    public boolean isArray() {
      throw new UnsupportedOperationException();
    }

    public boolean isSynthetic() {
      throw new UnsupportedOperationException();
    }

    public String toString(Object instance) {
      throw new UnsupportedOperationException();
    }

    public boolean isPrivate() {
      throw new UnsupportedOperationException();
    }

    public boolean isProtected() {
      throw new UnsupportedOperationException();
    }

    public boolean isPublic() {
      throw new UnsupportedOperationException();
    }

    public boolean isPackagePrivate() {
      throw new UnsupportedOperationException();
    }

    public Class<?> getType() {
      throw new UnsupportedOperationException();
    }

    public boolean isParameterized() {
      throw new UnsupportedOperationException();
    }

    public List<Type> getParameterTypes() {
      throw new UnsupportedOperationException();
    }

    public List<? extends Annotation> getAnnotations() {
      throw new UnsupportedOperationException();
    }

    public <T extends Annotation> T getAnnotation(Class<T> annotationClass) {
      throw new UnsupportedOperationException();
    }
  }
}
