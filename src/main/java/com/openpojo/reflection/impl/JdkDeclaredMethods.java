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

package com.openpojo.reflection.impl;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.Set;

import com.openpojo.reflection.java.runtime.JavaRuntime;

/**
 * Methods a JDK class or interface declares, which keep the JDK's meaning in a class that extends it: next() of an
 * Iterator, size() of a Collection, hashCode() of Object.
 */
final class JdkDeclaredMethods {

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
   * that the class can override.
   */
  static boolean declares(Class<?> clazz, String name, Class<?>[] parameterTypes) {
    final Set<Class<?>> supertypes = new LinkedHashSet<Class<?>>();
    addSupertypes(clazz, supertypes);
    for (Class<?> supertype : supertypes)
      if (JavaRuntime.isJdkClass(supertype) && declaresOverridable(supertype, name, parameterTypes))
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

  /**
   * Only a public or protected instance method of the JDK can be overridden outside the JDK's packages.
   */
  private static boolean declaresOverridable(Class<?> type, String name, Class<?>[] parameterTypes) {
    try {
      final Method method = type.getDeclaredMethod(name, parameterTypes);
      final int modifiers = method.getModifiers();
      return !Modifier.isStatic(modifiers) && (Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers));
    } catch (NoSuchMethodException notDeclared) {
      return false;
    }
  }
}
