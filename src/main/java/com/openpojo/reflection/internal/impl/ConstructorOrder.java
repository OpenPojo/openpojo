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

/**
 * The order a class's constructors are listed in: fewest parameters first. Of those with the same number, one that
 * takes its own class, such as a copy constructor, comes after the others: it needs an instance of the class, so it
 * cannot be the first way to make one. Then they go by the fully qualified names of their parameter types, one
 * parameter at a time. The JVM lists them in an order that can change from one start to the next, and the first of
 * those that tie in length is the one an instance is made through.
 *
 * @author oshoukry
 */
final class ConstructorOrder implements Comparator<Constructor<?>> {

  public int compare(final Constructor<?> first, final Constructor<?> second) {
    final Class<?>[] firstTypes = first.getParameterTypes();
    final Class<?>[] secondTypes = second.getParameterTypes();

    int order = firstTypes.length - secondTypes.length;
    if (order == 0)
      order = Boolean.compare(takesItsOwnClass(first, firstTypes), takesItsOwnClass(second, secondTypes));
    for (int index = 0; order == 0 && index < firstTypes.length; index++)
      order = firstTypes[index].getName().compareTo(secondTypes[index].getName());
    return order;
  }

  private static boolean takesItsOwnClass(final Constructor<?> constructor, final Class<?>[] parameterTypes) {
    for (final Class<?> type : parameterTypes)
      if (type == constructor.getDeclaringClass())
        return true;
    return false;
  }
}
