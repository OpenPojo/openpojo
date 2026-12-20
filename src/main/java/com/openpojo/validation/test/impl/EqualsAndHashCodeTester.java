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
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.PojoParameter;
import com.openpojo.reflection.internal.construct.ConstructorBinder;
import com.openpojo.reflection.internal.construct.ConstructorBinding;
import com.openpojo.reflection.internal.construct.ConstructorBindings;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.reflection.java.type.Primitives;
import com.openpojo.validation.Violations;
import com.openpojo.validation.test.Tester;

/**
 * Tests the {@code equals} and {@code hashCode} a class already has, on any class that overrides {@code equals},
 * records included. A class that overrides neither keeps identity semantics and is skipped.
 * <br>
 * The tester builds a baseline instance from random constructor arguments and random values for its other fields,
 * inherited ones included, an equal copy from equal but separate arguments and values, and for each field an instance
 * that differs from the baseline in that field only. A final field is changed through the constructor argument it is
 * assigned from, never by writing it, or, when no argument is assigned straight to it, through an argument of a type
 * that can hold it that changes no other field; the argument is changed until the field differs, as it may not when
 * the constructor clamps it. It checks that:
 * <ul>
 * <li>an instance equals itself, and not null or an instance of another type;</li>
 * <li>the baseline and its copy are equal in both directions and have the same hash code;</li>
 * <li>an unchanged instance keeps its hash code;</li>
 * <li>an instance that differs in a field is equal to the baseline in both directions or in neither;</li>
 * <li>an instance that differs in a field {@code equals} ignores keeps the baseline's hash code.</li>
 * </ul>
 * It logs which fields take part in {@code equals}, and warns about a field it could not vary. {@link #strict()} also
 * fails on those, except for the fields named when it was constructed.
 * <br>
 * A final field the constructor gives a new value in each instance, such as a random UUID, makes the copy differ from
 * the baseline in it: when they are still equal, {@code equals} ignores the field; when they are not, no two instances
 * are equal, and the tester warns that it checked {@code equals} only against the instance itself, null and another
 * type, which {@link #strict()} fails on unless the field is named. It warns the same way about an abstract class
 * whose {@code equals} uses a method the subclass generated for it implements, which returns a random value per
 * instance; {@link #strict()} always fails on that, as naming a field does not exempt a method.
 * A final field the constructor gives a new object whose {@code equals} is identity, such as a lock or an
 * {@code AtomicLong}, is a field it could not vary.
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
   *     fields not to vary or fill, such as a cached hash code or an array a record compares by reference: every
   *     instance gets what the field holds when the first is built, the same constructor argument and the same value,
   *     and strict mode does not fail on them.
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
    RandomSource.reseed(pojoClass.getClazz());
    final String className = "[" + pojoClass.getClazz().getName() + "] ";
    if (!implementsEquals(pojoClass.getClazz())) {
      logger().debug("Class {0}keeps identity equals(), or declares equals() or hashCode() abstract, skipping",
          className);
      return;
    }

    final List<PojoField> fields = instanceFieldsUpTheHierarchy(pojoClass);
    final Recipe baselineRecipe = Recipe.of(pojoClass, fields, fieldSelector);
    final Object baseline = baselineRecipe.build();
    final Recipe recipe = baselineRecipe.keepingWhatSkippedFieldsHold(baseline, fields, fieldSelector);

    checkAgainstItselfNullAndAnotherType(className, baseline, violations);
    final Object copy;
    try {
      copy = recipe.twin().build();
    } catch (RuntimeException thrown) {
      violations.add(SeededMessage.of(className + "building an equal copy " + whyBuildingFailed(thrown)));
      return;
    }
    final Object sameObjects = finalFieldsThatDiffer(fields, baseline, copy).isEmpty() ? null : buildQuietly(recipe);
    final List<PojoField> generated = new ArrayList<PojoField>();
    final Map<PojoField, String> madeNew = new LinkedHashMap<PojoField, String>();
    if (sameObjects != null)
      for (final PojoField field : finalFieldsThatDiffer(fields, baseline, sameObjects)) {
        final Object value = field.get(baseline);
        if (keepsIdentityEquals(value) && keepsIdentityEquals(field.get(sameObjects)))
          madeNew.put(field, "the constructor makes a new [" + value.getClass().getName() + "], whose equals() is"
              + " identity, in each instance");
        else
          generated.add(field);
      }
    try {
      if (!checkTheCopy(className, baseline, copy, sameObjects, generated, fields, violations))
        return;
    } catch (RuntimeException thrown) {
      violations.add(SeededMessage.of(className + "equals() or hashCode() threw " + thrown
          + " comparing two equal instances"));
      return;
    }

    final List<String> inEquals = new ArrayList<String>();
    final List<String> ignored = new ArrayList<String>();
    final Map<String, String> notVaried = new LinkedHashMap<String, String>();
    final List<PojoField> toTest = fieldSelector.fieldsToTest(fields);
    final List<PojoField> comparable = new ArrayList<PojoField>(toTest);
    comparable.removeAll(generated);
    comparable.removeAll(madeNew.keySet());
    for (final PojoField field : toTest) {
      final String name = nameOf(field, fields);
      if (madeNew.containsKey(field)) {
        notVaried.put(name, madeNew.get(field));
        continue;
      }
      if (generated.contains(field)) {
        ignored.add(name);
        continue;
      }
      final Variation variation = recipe.differingIn(field, baseline, comparable, fields);
      if (variation.reasonNotVaried != null) {
        notVaried.put(name, variation.reasonNotVaried);
        continue;
      }
      try {
        compare(className, name, baseline, variation.instance, inEquals, ignored, violations);
      } catch (RuntimeException thrown) {
        violations.add(SeededMessage.of(className + "equals() or hashCode() threw " + thrown + " when field ["
            + name + "] differs"));
      }
    }
    report(className, inEquals, ignored, notVaried, violations);
  }

  /**
   * The field's name, qualified by its declaring class when another field of the hierarchy has the same name.
   */
  private static String nameOf(final PojoField field, final List<PojoField> fields) {
    for (final PojoField other : fields)
      if (other != field && other.getName().equals(field.getName()))
        return field.getDeclaringPojoClass().getName() + "." + field.getName();
    return field.getName();
  }

  /**
   * A {@link ReflectionException}'s message, which names the constructor or method that threw, followed by the root
   * cause when the message leaves it out; for any other exception, its root cause.
   */
  private static String whyBuildingFailed(final RuntimeException thrown) {
    final Throwable root = rootCause(thrown);
    if (!(thrown instanceof ReflectionException) || thrown.getMessage() == null)
      return "threw " + root;
    final String message = thrown.getMessage();
    if (root == thrown || message.contains(root.toString()))
      return "failed: " + message;
    return "failed: " + message + ", caused by " + root;
  }

  /**
   * @return the last cause in the chain, or the last one not seen before when the chain loops.
   */
  private static Throwable rootCause(final Throwable thrown) {
    final Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
    Throwable root = thrown;
    for (Throwable cause = thrown; cause != null && seen.add(cause); cause = cause.getCause())
      root = cause;
    return root;
  }

  private static void compare(final String className, final String field, final Object baseline,
                              final Object differing, final List<String> inEquals, final List<String> ignored,
                              final Violations violations) {
    final boolean equalFromBaseline = baseline.equals(differing);
    if (equalFromBaseline != differing.equals(baseline)) {
      violations.add(SeededMessage.of(className + "equals() is not symmetric when field [" + field + "] differs"));
    } else if (equalFromBaseline) {
      ignored.add(field);
      if (baseline.hashCode() != differing.hashCode())
        violations.add(SeededMessage.of(className + "hashCode() changed with field [" + field
            + "], which equals() ignores; if it caches the hash code, name it in the tester's constructor"));
    } else {
      inEquals.add(field);
    }
  }

  private static void checkAgainstItselfNullAndAnotherType(final String className, final Object instance,
                                                           final Violations violations) {
    check(className + "x.equals(x)", instance, instance, true, violations);
    check(className + "equals(null)", instance, null, false, violations);
    check(className + "equals(an instance of another type)", instance, new Object(), false, violations);
  }

  private static void check(final String call, final Object instance, final Object other, final boolean expected,
                            final Violations violations) {
    try {
      if (instance.equals(other) != expected)
        violations.add(SeededMessage.of(call + " returned " + !expected));
    } catch (RuntimeException thrown) {
      violations.add(SeededMessage.of(call + " threw " + thrown));
    }
  }

  /**
   * @param sameObjects
   *     an instance built from the very argument and value objects the baseline was, so it differs from the baseline
   *     only in what the constructor makes itself; null when the copy differs from the baseline in no final field.
   * @param generated
   *     the final fields in which sameObjects differs from the baseline, because the constructor gives them a new value
   *     in each instance, such as a random UUID or the next number of a sequence.
   * @return true when the baseline and its copy are equal, so that varying a field says something.
   */
  private boolean checkTheCopy(final String className, final Object baseline, final Object copy,
                               final Object sameObjects, final List<PojoField> generated, final List<PojoField> fields,
                               final Violations violations) {
    final GeneratedMethods generatedMethods = GeneratedMethods.of(baseline, copy);
    if (!generatedMethods.exist())
      checkHashCodeIsStable(className, baseline, violations);
    final boolean equal;
    try {
      equal = baseline.equals(copy);
      if (equal != copy.equals(baseline)) {
        violations.add(SeededMessage.of(className + "equals() is not symmetric: an instance built from the same"
            + " constructor arguments and equal field values is equal to another in one direction only"));
        return false;
      }
    } catch (RuntimeException thrown) {
      if (!reportedApart(className + "comparing two instances threw " + thrown, baseline, sameObjects, generated,
          fields, generatedMethods, violations))
        throw thrown;
      return false;
    }
    if (!equal) {
      if (!reportedApart(className + "no two instances are equal", baseline, sameObjects, generated, fields,
          generatedMethods, violations))
        violations.add(SeededMessage.of(className + "an instance built from the same constructor arguments and equal"
            + " field values is not equal to another"));
      return false;
    }

    if (generatedMethods.exist())
      checkHashCodeIsStable(className, baseline, violations);
    if (baseline.hashCode() != copy.hashCode())
      violations.add(SeededMessage.of(className + (generated.isEmpty() || !hashCodeDiffers(baseline, sameObjects)
          ? "equal instances have different hashCode() values"
          : "hashCode() changed with " + describe(names(generated, fields)) + ", which equals() ignores; the"
              + " constructor gives it a new value in each instance")));
    return true;
  }

  /**
   * A generated method, such as the {@code size()} of an abstract {@code AbstractList}, can make {@code hashCode()}
   * run for ever, so the instance of a generated subclass is hashed only once it is known to equal its copy.
   */
  private static void checkHashCodeIsStable(final String className, final Object instance,
                                            final Violations violations) {
    if (instance.hashCode() != instance.hashCode())
      violations.add(SeededMessage.of(className
          + "hashCode() returned different values for the same unchanged instance"));
  }

  /**
   * Reports two instances built alike that the tester cannot make equal, when what keeps them apart explains it: final
   * fields the constructor gives a new value in each instance, when the baseline is not equal to sameObjects either,
   * or generated methods the comparison called. The tester warns; strict mode fails unless every such field is
   * skipped.
   *
   * @return false when nothing explains it, so the class fails as usual.
   */
  private boolean reportedApart(final String what, final Object baseline, final Object sameObjects,
                                final List<PojoField> generated, final List<PojoField> fields,
                                final GeneratedMethods generatedMethods, final Violations violations) {
    final List<PojoField> apartFields = generated.isEmpty() || isEqualTo(baseline, sameObjects)
        ? Collections.<PojoField>emptyList()
        : generated;
    final List<String> apartMethods = generatedMethods.calledSinceThatDiffer(logger());
    if (apartFields.isEmpty() && apartMethods.isEmpty())
      return false;

    final List<String> reasons = new ArrayList<String>();
    if (!apartFields.isEmpty())
      reasons.add("the constructor gives " + describe(names(apartFields, fields)) + " a new value in each instance");
    if (!apartMethods.isEmpty())
      reasons.add("the subclass generated for it implements [" + join(apartMethods) + "] with a new random value in"
          + " each instance");
    final String message = what + ", so equals() is checked only against the instance itself, null and another"
        + " type: " + join(reasons, "; ");
    logger().warn(message);
    if (strict && (anyNotSkipped(apartFields) || !apartMethods.isEmpty()))
      violations.add(SeededMessage.of(message));
    return true;
  }

  /**
   * @return true when the instance equals the other; false when it does not, or equals() throws.
   */
  private static boolean isEqualTo(final Object instance, final Object other) {
    try {
      return instance.equals(other);
    } catch (RuntimeException thrown) {
      return false;
    }
  }

  /**
   * @return true for an object other than an array whose class keeps {@link Object#equals(Object)}, so that no two
   * such objects are equal.
   */
  private static boolean keepsIdentityEquals(final Object value) {
    if (value == null || value.getClass().isArray())
      return false;
    try {
      return value.getClass().getMethod("equals", Object.class).getDeclaringClass() == Object.class;
    } catch (NoSuchMethodException e) {
      return false;
    }
  }

  private static boolean hashCodeDiffers(final Object instance, final Object other) {
    try {
      return instance.hashCode() != other.hashCode();
    } catch (RuntimeException thrown) {
      return false;
    }
  }

  /**
   * @return an instance built from the recipe, or null when building it fails.
   */
  private static Object buildQuietly(final Recipe recipe) {
    try {
      return recipe.build();
    } catch (RuntimeException thrown) {
      return null;
    }
  }

  /**
   * @return the final fields whose values differ between two instances built from the same recipe.
   */
  private static List<PojoField> finalFieldsThatDiffer(final List<PojoField> fields, final Object first,
                                                       final Object second) {
    final List<PojoField> differing = new ArrayList<PojoField>();
    for (final PojoField field : fieldsThatDiffer(fields, first, second))
      if (field.isFinal())
        differing.add(field);
    return differing;
  }

  private static List<PojoField> fieldsThatDiffer(final List<PojoField> fields, final Object first,
                                                  final Object second) {
    final List<PojoField> differing = new ArrayList<PojoField>();
    for (final PojoField field : fields)
      if (!areEqual(field.get(first), field.get(second)))
        differing.add(field);
    return differing;
  }

  private boolean anyNotSkipped(final List<PojoField> some) {
    for (final PojoField field : some)
      if (!fieldSelector.skips(field))
        return true;
    return false;
  }

  private static List<String> names(final List<PojoField> some, final List<PojoField> fields) {
    final List<String> names = new ArrayList<String>();
    for (final PojoField field : some)
      names.add(nameOf(field, fields));
    return names;
  }

  /**
   * @return "field [a]" for one name, "fields [a, b]" for several.
   */
  private static String describe(final List<String> names) {
    return (names.size() == 1 ? "field [" + names.get(0) : "fields [" + join(names)) + "]";
  }

  private static String join(final List<String> names) {
    return join(names, ", ");
  }

  private static String join(final List<String> parts, final String separator) {
    final StringBuilder joined = new StringBuilder();
    for (final String part : parts)
      joined.append(joined.length() == 0 ? "" : separator).append(part);
    return joined.toString();
  }

  private void report(final String className, final List<String> inEquals, final List<String> ignored,
                      final Map<String, String> notVaried, final Violations violations) {
    logger().info("Class {0}takes part in equals(): {1}; equals() ignores {2}", className, inEquals, ignored);
    for (final Map.Entry<String, String> field : notVaried.entrySet()) {
      final String message = className + "could not vary field [" + field.getKey() + "], so whether it"
          + " takes part in equals() is not checked: " + field.getValue();
      logger().warn(message);
      if (strict)
        violations.add(SeededMessage.of(message));
    }
    if (strict)
      for (final String field : ignored)
        violations.add(SeededMessage.of(className + "field [" + field + "] does not take part in equals()"));
  }

  private Logger logger() {
    return LoggerFactory.getLogger(getClass());
  }

  /**
   * The constructor, its arguments and the values of the other fields an instance is built from.
   */
  private static final class Recipe {
    private final PojoClass pojoClass;
    private final PojoMethod constructor;
    private final ConstructorBindings bindings;
    private final Object[] arguments;
    private final Set<Integer> argumentsOfSkippedFields;
    private final Map<PojoField, Object> values;
    private final Map<PojoField, Object> heldBySkippedFields;

    private Recipe(final PojoClass pojoClass, final PojoMethod constructor, final ConstructorBindings bindings,
                   final Object[] arguments, final Set<Integer> argumentsOfSkippedFields,
                   final Map<PojoField, Object> values, final Map<PojoField, Object> heldBySkippedFields) {
      this.pojoClass = pojoClass;
      this.constructor = constructor;
      this.bindings = bindings;
      this.arguments = arguments;
      this.argumentsOfSkippedFields = argumentsOfSkippedFields;
      this.values = values;
      this.heldBySkippedFields = heldBySkippedFields;
    }

    /**
     * Random arguments for the chosen constructor and random values for every non-final field not skipped; a skipped
     * field keeps what the constructor gives it.
     */
    static Recipe of(final PojoClass pojoClass, final List<PojoField> fields, final FieldSelector selector) {
      final ConstructorBindings bindings = hasFinalField(fields)
          ? ConstructorBinder.bindFinalFieldsUpTheHierarchy(pojoClass)
          : null;
      final PojoMethod constructor = chooseConstructor(pojoClass, fields, bindings, selector);
      final Object[] arguments = constructor == null
          ? new Object[0]
          : randomArgumentsFor(pojoClass, constructor);
      final Set<Integer> argumentsOfSkippedFields = new HashSet<Integer>();
      final Map<PojoField, Object> values = new LinkedHashMap<PojoField, Object>();
      for (final PojoField field : fields) {
        if (!selector.skips(field)) {
          if (!field.isFinal())
            values.put(field, differentRandomValue(field, null));
        } else if (field.isFinal()) {
          final ConstructorBinding binding = bindingOfASkippedField(bindings, field);
          if (binding != null && binding.getConstructor().equals(constructor))
            argumentsOfSkippedFields.add(binding.getParameterIndex());
        }
      }
      return new Recipe(pojoClass, constructor, bindings, arguments, argumentsOfSkippedFields, values,
          Collections.<PojoField, Object>emptyMap());
    }

    /**
     * @return this recipe, also giving every instance it builds what each skipped field holds in the freshly built
     * baseline: the same constructor argument, final or not, and for a non-final field the same value, so a value
     * the constructor or InstanceFactory randomizes, such as a {@code @BusinessKey}, is the same in equal instances.
     */
    Recipe keepingWhatSkippedFieldsHold(final Object baseline, final List<PojoField> fields,
                                        final FieldSelector selector) {
      final Set<Integer> kept = new HashSet<Integer>(argumentsOfSkippedFields);
      final Map<PojoField, Object> held = new LinkedHashMap<PojoField, Object>();
      for (final PojoField field : fields) {
        if (!selector.skips(field))
          continue;
        final Object value = field.get(baseline);
        if (!field.isFinal())
          held.put(field, value);
        for (int i = 0; i < arguments.length; i++)
          if (value != null && value == arguments[i])
            kept.add(i);
      }
      return new Recipe(pojoClass, constructor, bindings, arguments, kept, values, held);
    }

    private Recipe with(final Object[] otherArguments, final Map<PojoField, Object> otherValues) {
      return new Recipe(pojoClass, constructor, bindings, otherArguments, argumentsOfSkippedFields, otherValues,
          heldBySkippedFields);
    }

    Object build() {
      final Object instance = InstanceFactory.getInstance(pojoClass, arguments.clone());
      for (final Map.Entry<PojoField, Object> value : values.entrySet())
        value.getKey().set(instance, value.getValue());
      for (final Map.Entry<PojoField, Object> value : heldBySkippedFields.entrySet())
        value.getKey().set(instance, value.getValue());
      return instance;
    }

    /**
     * @return a recipe with arguments and values equal to these but, where it can, not the same objects, so that an
     * equals comparing a field with == fails.
     */
    Recipe twin() {
      final Object[] twinArguments = new Object[arguments.length];
      for (int i = 0; i < arguments.length; i++)
        twinArguments[i] = argumentsOfSkippedFields.contains(i) ? arguments[i] : equalButSeparate(arguments[i]);
      final Map<PojoField, Object> twinValues = new LinkedHashMap<PojoField, Object>();
      for (final Map.Entry<PojoField, Object> value : values.entrySet())
        twinValues.put(value.getKey(), equalButSeparate(value.getValue()));
      return with(twinArguments, twinValues);
    }

    /**
     * @param baseline
     *     the instance built from this recipe that the variation is to differ from.
     * @param comparable
     *     the fields a variation of a final field no constructor argument is bound to must not differ in, besides it.
     * @param fields
     *     every field of the hierarchy, to name the others.
     */
    Variation differingIn(final PojoField field, final Object baseline, final List<PojoField> comparable,
                          final List<PojoField> fields) {
      if (!field.isFinal()) {
        final Object different = differentRandomValue(field, values.get(field));
        if (different == null)
          return Variation.notVaried(noSecondValueOf(field.getType(), "the one it holds"));
        final Map<PojoField, Object> differentValues = new LinkedHashMap<PojoField, Object>(values);
        differentValues.put(field, different);
        return Variation.buildFrom(with(arguments, differentValues));
      }

      final ConstructorBinding binding = bindings.get(field);
      if (binding != null) {
        if (!binding.getConstructor().equals(constructor))
          return Variation.notVaried("it is assigned by another constructor than the other fields, " + binding);
        return throughArgument(binding.getParameterIndex(), field, baseline, null, fields);
      }
      final List<Integer> candidates = argumentsThatCouldHold(field);
      if (candidates.isEmpty())
        return Variation.notVaried("the constructor used, [" + describeConstructor() + "], takes no argument of a type"
            + " that can hold it");
      final List<String> reasons = new ArrayList<String>();
      for (final int index : candidates) {
        final Variation variation = throughArgument(index, field, baseline, comparable, fields);
        if (variation.reasonNotVaried == null)
          return variation;
        reasons.add(variation.reasonNotVaried);
      }
      return Variation.notVaried(join(reasons, "; "));
    }

    /**
     * Tries other values of the argument at index, up to {@link #ATTEMPTS_FOR_A_DIFFERENT_VALUE}, until the field
     * differs from the baseline's, as when the constructor clamps the argument.
     *
     * @param others
     *     fields the variation must not differ in besides the field, or null when the field is bound to the argument.
     */
    private Variation throughArgument(final int index, final PojoField field, final Object baseline,
                                      final List<PojoField> others, final List<PojoField> fields) {
      final PojoParameter parameter = constructor.getPojoParameters().get(index);
      final Object held = field.get(baseline);
      for (int attempt = 0; attempt < ATTEMPTS_FOR_A_DIFFERENT_VALUE; attempt++) {
        final Object different = differentRandomValue(parameter, arguments[index]);
        if (different == null)
          return Variation.notVaried((others == null ? "" : "constructor argument " + index + " has ")
              + noSecondValueOf(parameter.getType(), "the argument"));
        final Object[] differentArguments = arguments.clone();
        differentArguments[index] = different;
        final Variation variation = Variation.buildFrom(with(differentArguments, values));
        if (variation.reasonNotVaried != null)
          return variation;
        if (areEqual(field.get(variation.instance), held))
          continue;
        if (others == null)
          return variation;
        final List<PojoField> alsoDiffering = fieldsThatDiffer(others, baseline, variation.instance);
        alsoDiffering.remove(field);
        if (alsoDiffering.isEmpty())
          return variation;
        return Variation.notVaried("changing constructor argument " + index + " also changes "
            + describe(names(alsoDiffering, fields)));
      }
      return Variation.notVaried("the " + ATTEMPTS_FOR_A_DIFFERENT_VALUE + " other values tried for constructor"
          + " argument " + index + " all left it unchanged");
    }

    /**
     * @return the constructor as Java prints it, such as {@code public com.example.Pojo(int)}.
     */
    private String describeConstructor() {
      if (constructor == null)
        return "none";
      try {
        return pojoClass.getClazz().getDeclaredConstructor(constructor.getParameterTypes()).toString();
      } catch (NoSuchMethodException notFound) {
        return String.valueOf(constructor);
      }
    }

    /**
     * @return the indexes of the constructor's parameters whose type the field's type can hold, or the other way,
     * except those that keep what a skipped field holds.
     */
    private List<Integer> argumentsThatCouldHold(final PojoField field) {
      final List<Integer> candidates = new ArrayList<Integer>();
      if (constructor == null)
        return candidates;
      final Class<?> fieldType = Primitives.getInstance().autoBox(field.getType());
      final Class<?>[] parameterTypes = constructor.getParameterTypes();
      for (int index = 0; index < parameterTypes.length; index++) {
        final Class<?> parameterType = Primitives.getInstance().autoBox(parameterTypes[index]);
        if (!argumentsOfSkippedFields.contains(index)
            && (fieldType.isAssignableFrom(parameterType) || parameterType.isAssignableFrom(fieldType)))
          candidates.add(index);
      }
      return candidates;
    }
  }

  /**
   * An instance that differs from the baseline in one field, or why there is none.
   */
  private static final class Variation {
    private final Object instance;
    private final String reasonNotVaried;

    private Variation(final Object instance, final String reasonNotVaried) {
      this.instance = instance;
      this.reasonNotVaried = reasonNotVaried;
    }

    static Variation buildFrom(final Recipe recipe) {
      try {
        return new Variation(recipe.build(), null);
      } catch (RuntimeException thrown) {
        return notVaried("building an instance with another value " + whyBuildingFailed(thrown));
      }
    }

    static Variation notVaried(final String reason) {
      return new Variation(null, reason);
    }
  }

  private static Object equalButSeparate(final Object value) {
    if (value instanceof String)
      return new String((String) value);
    if (value != null && value.getClass().isArray()) {
      final int length = Array.getLength(value);
      final Object copy = Array.newInstance(value.getClass().getComponentType(), length);
      System.arraycopy(value, 0, copy, 0, length);
      return copy;
    }
    if (isCloneableJdkUtil(value))
      return cloneOf(value);
    if (value instanceof BigDecimal)
      return new BigDecimal(((BigDecimal) value).unscaledValue(), ((BigDecimal) value).scale());
    if (value instanceof BigInteger)
      return new BigInteger(((BigInteger) value).toByteArray());
    if (value instanceof Integer)
      return Integer.valueOf(((Integer) value).intValue());
    if (value instanceof Long)
      return Long.valueOf(((Long) value).longValue());
    if (value instanceof Short)
      return Short.valueOf(((Short) value).shortValue());
    if (value instanceof Double)
      return Double.valueOf(((Double) value).doubleValue());
    if (value instanceof Float)
      return Float.valueOf(((Float) value).floatValue());
    return value;
  }

  /**
   * The java.util collections and Date are Cloneable with a public clone() that keeps their class and comparator.
   */
  private static boolean isCloneableJdkUtil(final Object value) {
    return value instanceof Cloneable && value.getClass().getName().startsWith("java.util.");
  }

  private static Object cloneOf(final Object value) {
    try {
      return value.getClass().getMethod("clone").invoke(value);
    } catch (Exception notCloneable) {
      return value;
    }
  }

  private static Object[] randomArgumentsFor(final PojoClass pojoClass, final PojoMethod constructor) {
    final List<PojoParameter> parameters = constructor.getPojoParameters();
    final Object[] arguments = new Object[parameters.size()];
    try {
      for (int index = 0; index < arguments.length; index++)
        arguments[index] = RandomFactory.getRandomValue(parameters.get(index));
    } catch (RuntimeException failure) {
      throw ReflectionException.getInstance("Failed to create parameters to pass to constructor for class ["
          + pojoClass.getName() + "] using constructor [" + constructor + "]", failure);
    }
    return arguments;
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

  /**
   * Why {@link #differentRandomValue} found none: the type has one value, or its random values are all alike, as those
   * of a bean whose fields are left null.
   */
  private static String noSecondValueOf(final Class<?> type, final String current) {
    if (type.isEnum() && type.getEnumConstants().length == 1)
      return "no second value of its type: [" + type.getName() + "] has one constant";
    return "no second value of its type: none of the " + ATTEMPTS_FOR_A_DIFFERENT_VALUE + " random values made for ["
        + type.getName() + "] differed from " + current + "; a RandomGenerator registered for that type can make"
        + " different ones";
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

  /**
   * The constructor most final fields are assigned from, so they can be varied through it; without any, the one with
   * fewest parameters.
   */
  private static PojoMethod chooseConstructor(final PojoClass pojoClass, final List<PojoField> fields,
                                              final ConstructorBindings bindings, final FieldSelector selector) {
    if (bindings != null) {
      final Map<PojoMethod, Integer> fieldsAssigned = new LinkedHashMap<PojoMethod, Integer>();
      PojoMethod chosen = null;
      for (final PojoField field : fields) {
        final ConstructorBinding binding = field.isFinal() && !selector.skips(field) ? bindings.get(field) : null;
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

  private static List<PojoField> instanceFieldsUpTheHierarchy(final PojoClass pojoClass) {
    final List<PojoField> fields = new ArrayList<PojoField>();
    for (PojoClass current = pojoClass; isOutsideTheJdk(current); current = current.getSuperClass())
      for (final PojoField field : current.getPojoFields())
        if (!field.isStatic() && !field.isSynthetic() && field.isAccessible())
          fields.add(field);
    return fields;
  }

  /**
   * A JDK superclass's fields are its own business: they are neither filled nor varied.
   */
  private static boolean isOutsideTheJdk(final PojoClass pojoClass) {
    return pojoClass != null && !JavaRuntime.isJdkClass(pojoClass.getClazz());
  }

  private static boolean hasFinalField(final List<PojoField> fields) {
    for (final PojoField field : fields)
      if (field.isFinal())
        return true;
    return false;
  }

  /**
   * A skipped field is never varied, so a constructor that would need ASM to bind it is no reason to fail.
   */
  private static ConstructorBinding bindingOfASkippedField(final ConstructorBindings bindings, final PojoField field) {
    try {
      return bindings.get(field);
    } catch (RuntimeException refusal) {
      if (ASMNotLoadedException.findIn(refusal) == null)
        throw refusal;
      return null;
    }
  }

  /**
   * @return true when the class has a concrete equals of its own or inherited, other than Object's, and a concrete
   * hashCode; an abstract one only obliges subclasses to write theirs.
   */
  private static boolean implementsEquals(final Class<?> clazz) {
    try {
      final Method equals = clazz.getMethod("equals", Object.class);
      final Method hashCode = clazz.getMethod("hashCode");
      return equals.getDeclaringClass() != Object.class
          && !Modifier.isAbstract(equals.getModifiers())
          && !Modifier.isAbstract(hashCode.getModifiers());
    } catch (NoSuchMethodException e) {
      return false;
    }
  }
}
