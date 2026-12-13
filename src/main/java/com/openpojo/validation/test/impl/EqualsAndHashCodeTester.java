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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.ConstructorBinder;
import com.openpojo.reflection.construct.ConstructorBinding;
import com.openpojo.reflection.construct.ConstructorBindings;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.validation.Violations;
import com.openpojo.validation.test.Tester;

/**
 * Tests the {@code equals} and {@code hashCode} a class already has, on any class that overrides {@code equals},
 * records included. A class that overrides neither keeps identity semantics and is skipped.
 * <br>
 * The tester builds a baseline instance from random constructor arguments and random values for its other fields, an
 * equal copy from the same arguments and values, and for each field an instance that differs from the baseline in
 * that field only. A final field is changed through the constructor argument it is assigned from, never by writing it.
 * It checks that:
 * <ul>
 * <li>an instance equals itself, and not null or an instance of another type;</li>
 * <li>the baseline and its copy are equal in both directions and have the same hash code;</li>
 * <li>an unchanged instance keeps its hash code;</li>
 * <li>an instance that differs in a field {@code equals} ignores keeps the baseline's hash code.</li>
 * </ul>
 * It logs which fields take part in {@code equals}, and warns about a field it could not vary. {@link #strict()} also
 * fails on those, except for the fields named when it was constructed.
 */
public class EqualsAndHashCodeTester implements Tester {
  private static final int ATTEMPTS_FOR_A_DIFFERENT_VALUE = 20;
  private final String[] fieldNamesToSkip;
  private final FieldSelector fieldSelector;
  private final boolean strict;

  public EqualsAndHashCodeTester() {
    this(new String[0]);
  }

  /**
   * @param fieldNamesToSkip
   *     fields not to vary, such as a cached hash code; strict mode does not fail on them.
   */
  public EqualsAndHashCodeTester(String... fieldNamesToSkip) {
    this(false, fieldNamesToSkip);
  }

  private EqualsAndHashCodeTester(boolean strict, String... fieldNamesToSkip) {
    this.strict = strict;
    this.fieldNamesToSkip = fieldNamesToSkip.clone();
    this.fieldSelector = new FieldSelector(getClass(), fieldNamesToSkip);
  }

  /**
   * @return a tester that also fails when a field does not take part in {@code equals} or could not be varied,
   * except for the fields this one skips.
   */
  public EqualsAndHashCodeTester strict() {
    return new EqualsAndHashCodeTester(true, fieldNamesToSkip);
  }

  public void run(final PojoClass pojoClass) {
    Violations.run(this, pojoClass);
  }

  public void run(final PojoClass pojoClass, final Violations violations) {
    final String className = "[" + pojoClass.getClazz().getName() + "] ";
    if (!overridesEquals(pojoClass.getClazz())) {
      logger().debug("Class {0}keeps identity equals(), skipping", className);
      return;
    }

    final List<PojoField> fields = instanceFields(pojoClass);
    final ConstructorBindings bindings = hasFinalField(fields) ? ConstructorBinder.bindFinalFields(pojoClass) : null;
    final PojoMethod constructor = chooseConstructor(pojoClass, fields, bindings);
    final Object[] arguments = constructor == null
        ? new Object[0]
        : InstanceFactory.generateRandomValuesForParameters(pojoClass, constructor);
    final Map<PojoField, Object> values = randomValuesForNonFinalFields(fields);

    final Object baseline = build(pojoClass, arguments, values);
    final Object copy = build(pojoClass, arguments, values);

    checkAgainstItselfNullAndAnotherType(className, baseline, violations);
    if (!checkTheCopy(className, baseline, copy, violations))
      return;

    final List<String> inEquals = new ArrayList<String>();
    final List<String> ignored = new ArrayList<String>();
    final Map<String, String> notVaried = new LinkedHashMap<String, String>();
    for (final PojoField field : fieldSelector.fieldsToTest(pojoClass)) {
      if (!fields.contains(field))
        continue;
      final Object differing;
      try {
        differing = differingIn(field, pojoClass, constructor, arguments, values, bindings, notVaried);
      } catch (RuntimeException rejected) {
        notVaried.put(field.getName(), "the constructor rejected another value, " + rejected);
        continue;
      }
      if (differing == null)
        continue;
      if (baseline.equals(differing) && differing.equals(baseline)) {
        ignored.add(field.getName());
        if (baseline.hashCode() != differing.hashCode())
          violations.add(className + "hashCode() changed with field [" + field.getName() + "], which equals() ignores");
      } else {
        inEquals.add(field.getName());
      }
    }
    report(className, inEquals, ignored, notVaried, violations);
  }

  private void checkAgainstItselfNullAndAnotherType(final String className, final Object instance,
                                                    final Violations violations) {
    if (!instance.equals(instance))
      violations.add(className + "x.equals(x) returned false");
    try {
      if (instance.equals(null))
        violations.add(className + "equals(null) returned true");
    } catch (RuntimeException thrown) {
      violations.add(className + "equals(null) threw " + thrown);
    }
    try {
      if (instance.equals(new Object()))
        violations.add(className + "equals(an instance of another type) returned true");
    } catch (RuntimeException thrown) {
      violations.add(className + "equals(an instance of another type) threw " + thrown);
    }
  }

  /**
   * @return true when the baseline and its copy are equal, so that varying a field says something.
   */
  private boolean checkTheCopy(final String className, final Object baseline, final Object copy,
                               final Violations violations) {
    final int hashCode = baseline.hashCode();
    if (hashCode != baseline.hashCode())
      violations.add(className + "hashCode() returned different values for the same unchanged instance");

    final boolean equal = baseline.equals(copy);
    if (equal != copy.equals(baseline)) {
      violations.add(className + "equals() is not symmetric: an instance built from the same constructor arguments"
          + " and field values is equal to another in one direction only");
      return false;
    }
    if (!equal) {
      violations.add(className + "an instance built from the same constructor arguments and field values is not"
          + " equal to another");
      return false;
    }
    if (hashCode != copy.hashCode())
      violations.add(className + "equal instances have different hashCode() values");
    return true;
  }

  private Object differingIn(final PojoField field, final PojoClass pojoClass, final PojoMethod constructor,
                             final Object[] arguments, final Map<PojoField, Object> values,
                             final ConstructorBindings bindings, final Map<String, String> notVaried) {
    if (!field.isFinal()) {
      final Object different = differentRandomValue(field, values.get(field));
      if (different == null) {
        notVaried.put(field.getName(), "no second value of its type");
        return null;
      }
      final Map<PojoField, Object> differentValues = new LinkedHashMap<PojoField, Object>(values);
      differentValues.put(field, different);
      return build(pojoClass, arguments, differentValues);
    }

    final ConstructorBinding binding = bindings.get(field);
    if (binding == null) {
      notVaried.put(field.getName(), "no constructor argument is assigned to it");
      return null;
    }
    if (!binding.getConstructor().equals(constructor)) {
      notVaried.put(field.getName(), "it is assigned by another constructor than the other fields, " + binding);
      return null;
    }
    final int index = binding.getParameterIndex();
    final Object different = differentRandomValue(constructor.getPojoParameters().get(index), arguments[index]);
    if (different == null) {
      notVaried.put(field.getName(), "no second value of its type");
      return null;
    }
    final Object[] differentArguments = arguments.clone();
    differentArguments[index] = different;
    return build(pojoClass, differentArguments, values);
  }

  private void report(final String className, final List<String> inEquals, final List<String> ignored,
                      final Map<String, String> notVaried, final Violations violations) {
    logger().info("Class {0}takes part in equals(): {1}; equals() ignores {2}", className, inEquals, ignored);
    for (final Map.Entry<String, String> field : notVaried.entrySet()) {
      final String message = className + "could not vary field [" + field.getKey() + "], so whether it takes part"
          + " in equals() is not checked: " + field.getValue();
      logger().warn(message);
      if (strict)
        violations.add(message);
    }
    if (strict)
      for (final String field : ignored)
        violations.add(className + "field [" + field + "] does not take part in equals()");
  }

  private Logger logger() {
    return LoggerFactory.getLogger(getClass());
  }

  private static Object build(final PojoClass pojoClass, final Object[] arguments,
                              final Map<PojoField, Object> values) {
    final Object instance = InstanceFactory.getInstance(pojoClass, arguments.clone());
    for (final Map.Entry<PojoField, Object> value : values.entrySet())
      value.getKey().set(instance, value.getValue());
    return instance;
  }

  private static Map<PojoField, Object> randomValuesForNonFinalFields(final List<PojoField> fields) {
    final Map<PojoField, Object> values = new LinkedHashMap<PojoField, Object>();
    for (final PojoField field : fields)
      if (!field.isFinal())
        values.put(field, differentRandomValue(field, null));
    return values;
  }

  /**
   * @return a random value not equal to current, never null, or null when none was found.
   */
  private static Object differentRandomValue(final Parameterizable type, final Object current) {
    for (int attempt = 0; attempt < ATTEMPTS_FOR_A_DIFFERENT_VALUE; attempt++) {
      final Object candidate = RandomFactory.getRandomValue(type);
      if (candidate != null && !areEqual(candidate, current))
        return candidate;
    }
    return null;
  }

  private static boolean areEqual(final Object first, final Object second) {
    return first == null ? second == null : Arrays.deepEquals(new Object[] { first }, new Object[] { second });
  }

  /**
   * The constructor most final fields are assigned from, so they can be varied through it; without any, the one with
   * fewest parameters.
   */
  private static PojoMethod chooseConstructor(final PojoClass pojoClass, final List<PojoField> fields,
                                              final ConstructorBindings bindings) {
    if (bindings != null) {
      final Map<PojoMethod, Integer> fieldsAssigned = new LinkedHashMap<PojoMethod, Integer>();
      PojoMethod chosen = null;
      for (final PojoField field : fields) {
        final ConstructorBinding binding = field.isFinal() ? bindings.get(field) : null;
        if (binding == null)
          continue;
        final Integer count = fieldsAssigned.get(binding.getConstructor());
        fieldsAssigned.put(binding.getConstructor(), count == null ? 1 : count + 1);
        if (chosen == null || fieldsAssigned.get(binding.getConstructor()) > fieldsAssigned.get(chosen))
          chosen = binding.getConstructor();
      }
      if (chosen != null)
        return chosen;
    }
    PojoMethod fewestParameters = null;
    for (final PojoMethod constructor : pojoClass.getPojoConstructors()) {
      if (constructor.isSynthetic() || pojoClass.isAbstract() && constructor.isPrivate())
        continue;
      if (fewestParameters == null
          || constructor.getParameterTypes().length < fewestParameters.getParameterTypes().length)
        fewestParameters = constructor;
    }
    return fewestParameters;
  }

  private static List<PojoField> instanceFields(final PojoClass pojoClass) {
    final List<PojoField> fields = new ArrayList<PojoField>();
    for (final PojoField field : pojoClass.getPojoFields())
      if (!field.isStatic() && !field.isSynthetic() && field.isAccessible())
        fields.add(field);
    return fields;
  }

  private static boolean hasFinalField(final List<PojoField> fields) {
    for (final PojoField field : fields)
      if (field.isFinal())
        return true;
    return false;
  }

  private static boolean overridesEquals(final Class<?> clazz) {
    try {
      return clazz.getMethod("equals", Object.class).getDeclaringClass() != Object.class;
    } catch (NoSuchMethodException e) {
      return false;
    }
  }
}
