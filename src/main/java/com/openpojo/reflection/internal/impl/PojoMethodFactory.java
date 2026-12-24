/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.reflection.internal.impl;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

import com.openpojo.reflection.PojoMethod;

/**
 * This factory handles various method related operations on given Class or Field.
 *
 * @author oshoukry
 */
public class PojoMethodFactory {

  /**
   * Returns all methods on a given Class. Note: Constructors are treated as methods and will be returned in the list
   * as well, before the methods and in the same order on every JVM start: those that do not take their own class or
   * an array of it before those that do, such as a copy constructor. Each group goes fewest parameters first, and
   * those with the same number by the names of their parameter types as {@link Class#getName()} gives them.
   *
   * @param clazz
   *     The class to introspect for methods / constructors.
   * @return A list of all methods and constructors in a class.
   */
  public static List<PojoMethod> getPojoMethods(final Class<?> clazz) {
    final List<PojoMethod> pojoMethods = new LinkedList<PojoMethod>();

    final Constructor<?>[] constructors = clazz.getDeclaredConstructors();
    putInOrder(constructors);
    for (final Constructor<?> constructor : constructors) {
      pojoMethods.add(new PojoMethodImpl(constructor));
    }

    for (final Method method : clazz.getDeclaredMethods()) {
      pojoMethods.add(new PojoMethodImpl(method));
    }
    return Collections.unmodifiableList(pojoMethods);
  }

  static void putInOrder(final Constructor<?>[] constructors) {
    Arrays.sort(constructors, new ConstructorOrder());
  }

  /**
   * Returns a specific method given method name and parameters.
   *
   * @param clazz
   *     The Class that holds the method.
   * @param name
   *     The name of the method to return.
   * @param parameterTypes
   *     The Parameters to match.
   * @return A PojoMethod if found, or null otherwise.
   */
  public static PojoMethod getMethod(final Class<?> clazz, final String name, final Class<?>... parameterTypes) {
    for (final PojoMethod pojoMethod : getPojoMethods(clazz)) {
      if (pojoMethod.getName().equals(name) && Arrays.equals(pojoMethod.getParameterTypes(), parameterTypes)) {
        return pojoMethod;
      }
    }
    return null;
  }

  /**
   * Returns the Getter Method for a field.
   *
   * @param field
   *     The field to lookup the getter on.
   * @return The getter method or null if none exist.
   */
  public static PojoMethod getFieldGetter(final Field field) {
    return AccessorSearch.getter(field);
  }

  /**
   * Returns the Setter Method for a field.
   *
   * @param field
   *     The field to lookup the setter on.
   * @return The setter method or null if none exist.
   */
  public static PojoMethod getFieldSetter(final Field field) {
    return AccessorSearch.setter(field);
  }

  private PojoMethodFactory() {
      throw new UnsupportedOperationException(PojoMethodFactory.class.getName() + " should not be constructed!");
    }
}
