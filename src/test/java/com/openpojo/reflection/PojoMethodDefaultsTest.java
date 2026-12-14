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
import java.lang.reflect.Type;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

/**
 * The defaults a PojoMethod from outside OpenPojo gets without writing them.
 */
public class PojoMethodDefaultsTest {

  @Test
  public void aMethodFromOutsideOpenPojoIsAccessibleByDefault() {
    Assert.assertTrue(new OutsideMethod().isAccessible());
  }

  /**
   * A PojoMethod written outside OpenPojo: it implements every abstract method and leaves the defaults alone.
   */
  private static final class OutsideMethod implements PojoMethod {
    public String getName() {
      return "outside";
    }

    public Object invoke(Object instance, Object... parameters) {
      throw new UnsupportedOperationException();
    }

    public List<PojoParameter> getPojoParameters() {
      throw new UnsupportedOperationException();
    }

    public Class<?>[] getParameterTypes() {
      throw new UnsupportedOperationException();
    }

    public Type[] getGenericParameterTypes() {
      throw new UnsupportedOperationException();
    }

    public boolean isFinal() {
      throw new UnsupportedOperationException();
    }

    public boolean isSynthetic() {
      throw new UnsupportedOperationException();
    }

    public boolean isStatic() {
      throw new UnsupportedOperationException();
    }

    public boolean isConstructor() {
      throw new UnsupportedOperationException();
    }

    public boolean isAbstract() {
      throw new UnsupportedOperationException();
    }

    public Class<?> getReturnType() {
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

    public List<? extends Annotation> getAnnotations() {
      throw new UnsupportedOperationException();
    }

    public <T extends Annotation> T getAnnotation(Class<T> annotationClass) {
      throw new UnsupportedOperationException();
    }
  }
}
