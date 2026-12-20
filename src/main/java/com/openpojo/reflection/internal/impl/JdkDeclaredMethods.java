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

package com.openpojo.reflection.internal.impl;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.reflection.internal.runtime.JavaRuntime;

/**
 * Methods a JDK class or interface declares, which keep the JDK's meaning in a class that extends it: next() of an
 * Iterator, size() of a Collection, hashCode() of Object.
 */
final class JdkDeclaredMethods {
  /**
   * The public and protected instance methods a JDK class or interface declares: only those can be overridden outside
   * the JDK's packages. Kept for JDK types only, so nothing keeps OpenPojo's class loader alive.
   */
  private static final ClassValue<List<Method>> OVERRIDABLE = new ClassValue<List<Method>>() {
    @Override
    protected List<Method> computeValue(Class<?> type) {
      final List<Method> overridable = new ArrayList<Method>();
      for (Method method : type.getDeclaredMethods()) {
        final int modifiers = method.getModifiers();
        if (!Modifier.isStatic(modifiers) && (Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers)))
          overridable.add(method);
      }
      return Collections.unmodifiableList(overridable);
    }
  };

  private JdkDeclaredMethods() {
    throw new UnsupportedOperationException(JdkDeclaredMethods.class.getName() + " should not be constructed!");
  }

  /**
   * @param clazz
   *     a class.
   * @param name
   *     the name of a method.
   * @param parameterTypes
   *     its parameters.
   * @return true when a JDK class or interface above the class declares a method with this name and these parameters
   * that the class can override, or one the method overrides with narrower parameters, as accept(String) does
   * Consumer&lt;String&gt;'s accept(Object): the compiler adds a bridge method with the JDK's parameters to the class.
   */
  static boolean declares(Class<?> clazz, String name, Class<?>[] parameterTypes) {
    final Set<Class<?>> supertypes = new LinkedHashSet<Class<?>>();
    addSupertypes(clazz, supertypes);
    for (Class<?> supertype : supertypes)
      if (JavaRuntime.isJdkClass(supertype))
        for (Method method : OVERRIDABLE.get(supertype))
          if (method.getName().equals(name) && overriddenBy(method, clazz, parameterTypes))
            return true;
    return false;
  }

  private static void addSupertypes(Class<?> type, Set<Class<?>> supertypes) {
    if (type.getSuperclass() != null && supertypes.add(type.getSuperclass()))
      addSupertypes(type.getSuperclass(), supertypes);
    for (Class<?> anInterface : type.getInterfaces())
      if (supertypes.add(anInterface))
        addSupertypes(anInterface, supertypes);
  }

  private static boolean overriddenBy(Method method, Class<?> clazz, Class<?>[] parameterTypes) {
    final Class<?>[] declared = method.getParameterTypes();
    if (Arrays.equals(declared, parameterTypes))
      return true;
    if (declared.length != parameterTypes.length)
      return false;
    for (int i = 0; i < declared.length; i++)
      if (!declared[i].isAssignableFrom(parameterTypes[i]))
        return false;
    return hasBridge(clazz, method.getName(), declared);
  }

  /**
   * A bridge method with the JDK method's parameters, in the class or a class above it that is not of the JDK, tells
   * that a method with narrower parameters overrides it; without one, the method is only an overload.
   */
  private static boolean hasBridge(Class<?> clazz, String name, Class<?>[] parameterTypes) {
    for (Class<?> type = clazz; type != null && !JavaRuntime.isJdkClass(type); type = type.getSuperclass())
      try {
        if (type.getDeclaredMethod(name, parameterTypes).isBridge())
          return true;
      } catch (NoSuchMethodException ignored) {
        // not declared here: look above
      }
    return false;
  }
}
