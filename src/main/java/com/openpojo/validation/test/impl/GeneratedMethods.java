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

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.Logger;
import com.openpojo.reflection.internal.bytecode.asm.SubClassDefinition;
import com.openpojo.reflection.internal.runtime.Accessibility;

/**
 * The methods of two instances of a subclass OpenPojo generated for an abstract class. Each returns a random value
 * made at its first call and kept, for later calls, in a synthetic field of the instance, so the two instances return
 * different values. Taken before the instances are compared, it tells which methods the comparison called.
 */
final class GeneratedMethods {
  private final Watched first;
  private final Watched second;

  private GeneratedMethods(final Watched first, final Watched second) {
    this.first = first;
    this.second = second;
  }

  /**
   * @param first
   *     an instance about to be compared with second.
   */
  static GeneratedMethods of(final Object first, final Object second) {
    return new GeneratedMethods(new Watched(first), new Watched(second));
  }

  /**
   * @return true when the instances are of one generated subclass whose methods keep their values where they can be
   * read.
   */
  boolean exist() {
    return !first.valueFields.isEmpty() && first.instance.getClass() == second.instance.getClass();
  }

  /**
   * Calls each generated method on both instances. A method whose value an instance had already made, when that
   * instance had made none before the comparison, was called by it.
   *
   * @return the generated methods the comparison called that return different values in the two instances, such as
   * {@code get(int)}.
   */
  List<String> calledSinceThatDiffer(final Logger logger) {
    final List<String> called = new ArrayList<String>();
    if (!exist())
      return called;
    for (final Method method : first.instance.getClass().getDeclaredMethods()) {
      if (method.isSynthetic() || Modifier.isStatic(method.getModifiers()) || !keepsAValue(method))
        continue;
      try {
        final Object[] arguments = defaultArgumentsFor(method);
        final boolean calledOnFirst = first.wasCalled(method, arguments);
        final boolean calledOnSecond = second.wasCalled(method, arguments);
        if ((calledOnFirst || calledOnSecond) && !EqualsAndHashCodeTester.areEqual(
            method.invoke(first.instance, arguments), method.invoke(second.instance, arguments)))
          called.add(signatureOf(method));
      } catch (Exception notCallable) {
        logger.debug("Could not call generated method [{0}]: {1}", method, notCallable);
      }
    }
    Collections.sort(called);
    return called;
  }

  /**
   * @return false for a method that returns nothing, and for toString(), which the subclass implements by describing
   * the instance instead of with a random value.
   */
  private static boolean keepsAValue(final Method method) {
    return method.getReturnType() != void.class
        && !(method.getName().equals("toString") && method.getParameterTypes().length == 0);
  }

  private static Object[] defaultArgumentsFor(final Method method) {
    final Class<?>[] types = method.getParameterTypes();
    final Object[] arguments = new Object[types.length];
    for (int index = 0; index < types.length; index++)
      if (types[index].isPrimitive())
        arguments[index] = Array.get(Array.newInstance(types[index], 1), 0);
    return arguments;
  }

  /**
   * @return the method's name and the simple names of its parameter types, as in {@code get(int)}.
   */
  private static String signatureOf(final Method method) {
    final StringBuilder signature = new StringBuilder(method.getName()).append('(');
    final Class<?>[] types = method.getParameterTypes();
    for (int index = 0; index < types.length; index++)
      signature.append(index == 0 ? "" : ", ").append(types[index].getSimpleName());
    return signature.append(')').toString();
  }

  private static final class Watched {
    private final Object instance;
    private final List<Field> valueFields;
    private final boolean noValueMadeYet;

    private Watched(final Object instance) {
      this.instance = instance;
      this.valueFields = valueFieldsOf(instance);
      this.noValueMadeYet = countUnset() == valueFields.size();
    }

    /**
     * @return true when calling the method made no value, because one was made since this was taken.
     */
    boolean wasCalled(final Method method, final Object[] arguments) throws Exception {
      final int unsetBefore = countUnset();
      method.invoke(instance, arguments);
      return noValueMadeYet && countUnset() == unsetBefore;
    }

    private int countUnset() {
      int unset = 0;
      for (final Field field : valueFields) {
        try {
          if (field.get(instance) == null)
            unset++;
        } catch (IllegalAccessException unreadable) {
          unset++;
        }
      }
      return unset;
    }

    /**
     * @return the instance fields of a generated subclass, all synthetic, each holding the value of one of its methods;
     * none when the instance is of another class, or the fields cannot be read.
     */
    private static List<Field> valueFieldsOf(final Object instance) {
      final List<Field> fields = new ArrayList<Field>();
      if (!instance.getClass().getName().endsWith(SubClassDefinition.GENERATED_CLASS_POSTFIX))
        return fields;
      for (final Field field : instance.getClass().getDeclaredFields()) {
        if (!field.isSynthetic() || Modifier.isStatic(field.getModifiers()))
          continue;
        if (!Accessibility.trySetAccessible(field))
          return Collections.emptyList();
        fields.add(field);
      }
      return fields;
    }
  }
}
