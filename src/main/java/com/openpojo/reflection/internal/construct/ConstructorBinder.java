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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.PojoParameter;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.reflection.internal.type.Primitives;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;

/**
 * Finds which constructor argument each final instance field is assigned from, without writing to any final field.
 * <br>
 * For every constructor, most parameters first, the binder builds one instance from random arguments, then one more
 * instance per parameter with only that argument changed. A final field is bound to argument <i>i</i> when it holds
 * (an equal copy of) argument <i>i</i> in both instances where argument <i>i</i> differed, and does not change when
 * any other argument changes. Fields that are derived, constant, or combined from several arguments stay unbound.
 * <br>
 * Starting with JEP 500 (JDK 26) the JDK warns on reflective writes to final fields and a later release denies them,
 * so testers use these bindings to put a value into a final field through its constructor instead.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class ConstructorBinder {
  private static final int ATTEMPTS_FOR_A_DIFFERENT_VALUE = 20;
  /**
   * Extra random values a binding must hold for. Two random probes can both survive a transformation, for example two
   * digit-only strings through toUpperCase, and make a derived field look assigned from the argument.
   */
  private static final int CONFIRMING_PROBES = 3;
  private static final Logger LOGGER = LoggerFactory.getLogger(ConstructorBinder.class);

  /**
   * @param pojoClass
   *     the class whose final instance fields to bind.
   * @return the bindings found; a field with no binding is not assigned straight from any constructor argument.
   */
  public static ConstructorBindings bindFinalFields(final PojoClass pojoClass) {
    return bind(pojoClass, getFinalInstanceFields(pojoClass));
  }

  /**
   * @param pojoClass
   *     the class whose final instance fields, and those it inherits, to bind to its own constructors' arguments.
   * @return the bindings found; an inherited field is bound when a constructor passes an argument through to it, as
   * through {@code super(...)}. The fields of JDK superclasses are left out.
   */
  public static ConstructorBindings bindFinalFieldsUpTheHierarchy(final PojoClass pojoClass) {
    final List<PojoField> fields = new ArrayList<PojoField>();
    for (PojoClass current = pojoClass; current != null && !JavaRuntime.isJdkClass(current.getClazz());
         current = current.getSuperClass())
      fields.addAll(getFinalInstanceFields(current));
    return bind(pojoClass, fields);
  }

  private static ConstructorBindings bind(final PojoClass pojoClass, final List<PojoField> unbound) {
    final Map<String, ConstructorBinding> bindings = new HashMap<String, ConstructorBinding>();
    final Map<String, RuntimeException> asmRefusals = new HashMap<String, RuntimeException>();

    for (final PojoMethod constructor : getConstructorsMostParametersFirst(pojoClass)) {
      if (unbound.isEmpty())
        break;
      try {
        bindThroughConstructor(pojoClass, constructor, unbound, bindings);
      } catch (RuntimeException e) {
        if (ASMNotLoadedException.findIn(e) == null)
          throw e;
        recordRefusalForFieldsItCouldBind(e, constructor, unbound, asmRefusals);
      }
    }
    asmRefusals.keySet().removeAll(bindings.keySet());
    return new ConstructorBindings(bindings, asmRefusals);
  }

  /**
   * A constructor that needed ASM could only have bound a field whose type shares values with one of its parameters.
   */
  private static void recordRefusalForFieldsItCouldBind(final RuntimeException refusal,
                                                        final PojoMethod constructor,
                                                        final List<PojoField> unbound,
                                                        final Map<String, RuntimeException> asmRefusals) {
    for (final PojoField field : unbound) {
      if (!asmRefusals.containsKey(ConstructorBindings.keyOf(field)) && anyParameterCouldHold(constructor, field))
        asmRefusals.put(ConstructorBindings.keyOf(field), refusal);
    }
  }

  private static boolean anyParameterCouldHold(final PojoMethod constructor, final PojoField field) {
    final Class<?> fieldType = Primitives.getInstance().autoBox(field.getType());
    for (final Class<?> parameterType : constructor.getParameterTypes()) {
      final Class<?> boxedParameterType = Primitives.getInstance().autoBox(parameterType);
      if (fieldType.isAssignableFrom(boxedParameterType) || boxedParameterType.isAssignableFrom(fieldType))
        return true;
    }
    return false;
  }

  private static void bindThroughConstructor(final PojoClass pojoClass,
                                             final PojoMethod constructor,
                                             final List<PojoField> unbound,
                                             final Map<String, ConstructorBinding> bindings) {
    final List<PojoParameter> parameters = constructor.getPojoParameters();
    final Object[] baselineArguments;
    final Map<PojoField, Object> baselineValues;
    try {
      baselineArguments = ConstructorArguments.random(pojoClass, constructor);
      baselineValues = readFields(unbound, InstanceFactory.getInstance(pojoClass, baselineArguments));
    } catch (RuntimeException e) {
      if (ASMNotLoadedException.findIn(e) != null)
        throw e;
      LOGGER.debug("Skipping constructor [{0}] for binding final fields, it failed with random arguments [{1}]",
          constructor, String.valueOf(e));
      return;
    }

    final Object[] changedArguments = new Object[parameters.size()];
    final List<Map<PojoField, Object>> valuesWithArgumentChanged = new ArrayList<Map<PojoField, Object>>();
    for (int index = 0; index < parameters.size(); index++) {
      valuesWithArgumentChanged.add(null);
      final Object changedArgument = getDifferentRandomValue(parameters.get(index), baselineArguments[index]);
      if (changedArgument == null)
        continue;

      final Object[] arguments = baselineArguments.clone();
      arguments[index] = changedArgument;
      try {
        valuesWithArgumentChanged.set(index, readFields(unbound, InstanceFactory.getInstance(pojoClass, arguments)));
        changedArguments[index] = changedArgument;
      } catch (RuntimeException e) {
        LOGGER.debug("Constructor [{0}] failed when argument [{1}] changed [{2}]", constructor, index, String.valueOf(e));
      }
    }

    for (final Iterator<PojoField> iterator = unbound.iterator(); iterator.hasNext(); ) {
      final PojoField field = iterator.next();
      final int index = findBoundIndex(field, baselineArguments, baselineValues, changedArguments, valuesWithArgumentChanged);
      if (index >= 0 && holdsForOtherValues(pojoClass, field, parameters.get(index), baselineArguments, index)) {
        bindings.put(ConstructorBindings.keyOf(field), new ConstructorBinding(pojoClass, constructor, index));
        iterator.remove();
      }
    }
  }

  private static int findBoundIndex(final PojoField field,
                                    final Object[] baselineArguments,
                                    final Map<PojoField, Object> baselineValues,
                                    final Object[] changedArguments,
                                    final List<Map<PojoField, Object>> valuesWithArgumentChanged) {
    final Object baselineValue = baselineValues.get(field);
    int boundIndex = -1;
    for (int index = 0; index < baselineArguments.length; index++) {
      final Map<PojoField, Object> changedValues = valuesWithArgumentChanged.get(index);
      if (changedValues == null)
        continue;

      final boolean followsThisArgument = areEqual(baselineValue, baselineArguments[index])
          && areEqual(changedValues.get(field), changedArguments[index]);
      final boolean unchangedByThisArgument = areEqual(changedValues.get(field), baselineValue);

      if (followsThisArgument) {
        if (boundIndex >= 0)
          return -1;
        boundIndex = index;
      } else if (!unchangedByThisArgument) {
        return -1;
      }
    }
    return boundIndex;
  }

  /**
   * @return true when the field equals the argument at index for each of several more random values of that argument.
   */
  private static boolean holdsForOtherValues(final PojoClass pojoClass,
                                             final PojoField field,
                                             final PojoParameter parameter,
                                             final Object[] baselineArguments,
                                             final int index) {
    for (int probe = 0; probe < CONFIRMING_PROBES; probe++) {
      final Object[] arguments = baselineArguments.clone();
      arguments[index] = getDifferentRandomValue(parameter, baselineArguments[index]);
      if (arguments[index] == null)
        continue;
      try {
        if (!areEqual(field.get(InstanceFactory.getInstance(pojoClass, arguments)), arguments[index]))
          return false;
      } catch (RuntimeException e) {
        LOGGER.debug("Constructor failed while confirming [{0}] with argument [{1}] [{2}]", field, index, String.valueOf(e));
      }
    }
    return true;
  }

  private static Object getDifferentRandomValue(final PojoParameter parameter, final Object current) {
    if (current == null)
      return null;
    for (int attempt = 0; attempt < ATTEMPTS_FOR_A_DIFFERENT_VALUE; attempt++) {
      final Object candidate = RandomFactory.getRandomValue(parameter);
      if (candidate != null && !areEqual(candidate, current))
        return candidate;
    }
    return null;
  }

  private static Map<PojoField, Object> readFields(final List<PojoField> fields, final Object instance) {
    final Map<PojoField, Object> values = new HashMap<PojoField, Object>();
    for (final PojoField field : fields)
      values.put(field, field.get(instance));
    return values;
  }

  private static List<PojoField> getFinalInstanceFields(final PojoClass pojoClass) {
    final List<PojoField> fields = new ArrayList<PojoField>();
    for (final PojoField field : pojoClass.getPojoFields())
      if (field.isFinal() && !field.isStatic() && !field.isSynthetic() && field.isAccessible())
        fields.add(field);
    return fields;
  }

  private static List<PojoMethod> getConstructorsMostParametersFirst(final PojoClass pojoClass) {
    final List<PojoMethod> constructors = new ArrayList<PojoMethod>();
    for (final PojoMethod constructor : pojoClass.getPojoConstructors())
      if (!constructor.isSynthetic()
          && !(pojoClass.isAbstract() && constructor.isPrivate())
          && constructor.getParameterTypes().length > 0)
        constructors.add(constructor);

    Collections.sort(constructors, new Comparator<PojoMethod>() {
      public int compare(PojoMethod first, PojoMethod second) {
        return second.getParameterTypes().length - first.getParameterTypes().length;
      }
    });
    return constructors;
  }

  static boolean areEqual(final Object first, final Object second) {
    if (first == second)
      return true;
    if (first == null || second == null)
      return false;
    try {
      return Arrays.deepEquals(new Object[] { first }, new Object[] { second });
    } catch (RuntimeException e) {
      return false;
    }
  }

  private ConstructorBinder() {
    throw new UnsupportedOperationException(ConstructorBinder.class.getName() + " should not be constructed!");
  }
}
