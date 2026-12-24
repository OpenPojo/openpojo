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

import java.lang.reflect.Constructor;
import java.util.Comparator;

import com.openpojo.reflection.internal.bytecode.asm.SubClassDefinition;

/**
 * The order a class's constructors are listed in. Those that do not take their own class come first: one that takes
 * its own class or an array of it, such as a copy constructor, needs an instance of the class, so it is not the first
 * way to make one. Each of the two groups goes fewest parameters first, and those with the same number by the names of
 * their parameter types as {@link Class#getName()} gives them, one parameter at a time: an array, whose name begins
 * with {@code [}, comes before a primitive and before a class in a package whose name is in lower case. The JVM lists
 * them in an order that can change from one start to the next, and the first of this order that can be called is the
 * one the least complete instance is made through.
 *
 * @author oshoukry
 */
final class ConstructorOrder implements Comparator<Constructor<?>> {

  public int compare(final Constructor<?> first, final Constructor<?> second) {
    final Class<?>[] firstTypes = first.getParameterTypes();
    final Class<?>[] secondTypes = second.getParameterTypes();

    int order = Boolean.compare(takesItsOwnClass(first, firstTypes), takesItsOwnClass(second, secondTypes));
    if (order == 0)
      order = firstTypes.length - secondTypes.length;
    for (int index = 0; order == 0 && index < firstTypes.length; index++)
      order = firstTypes[index].getName().compareTo(secondTypes[index].getName());
    return order;
  }

  private static boolean takesItsOwnClass(final Constructor<?> constructor, final Class<?>[] parameterTypes) {
    final Class<?> ownClass = classMadeThrough(constructor);
    for (final Class<?> type : parameterTypes)
      if (elementTypeOf(type) == ownClass)
        return true;
    return false;
  }

  private static Class<?> elementTypeOf(final Class<?> type) {
    Class<?> elementType = type;
    while (elementType.isArray())
      elementType = elementType.getComponentType();
    return elementType;
  }

  /**
   * An abstract class is made through its generated subclass, whose constructors take what the abstract class's do:
   * there the class being made is the abstract one.
   */
  private static Class<?> classMadeThrough(final Constructor<?> constructor) {
    final Class<?> declaringClass = constructor.getDeclaringClass();
    if (declaringClass.getName().endsWith(SubClassDefinition.GENERATED_CLASS_POSTFIX))
      return declaringClass.getSuperclass();
    return declaringClass;
  }
}
