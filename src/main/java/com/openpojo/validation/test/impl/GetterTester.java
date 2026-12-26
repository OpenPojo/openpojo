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

import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoParameter;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.internal.construct.ConstructorBinder;
import com.openpojo.reflection.internal.construct.ConstructorBinding;
import com.openpojo.reflection.internal.construct.ConstructorBindings;
import com.openpojo.validation.Violations;
import com.openpojo.validation.internal.utils.SameInstanceIdentityHandlerStub;
import com.openpojo.validation.test.Tester;

import static com.openpojo.validation.internal.utils.ToStringHelper.safeToString;

/**
 * Test the getter and ensure it retrieves from the field being tested if and only if it has a getter defined.
 * Each getter is read for two random values of its field that differ, so one that returns a value of its own, or
 * another field's, fails whatever it returns; a type no second value can be made of, as an enum with one constant, is
 * tested with the one.
 *
 * @author oshoukry
 */
public class GetterTester implements Tester {
  private final FieldSelector fieldSelector;

  public GetterTester() {
    this(new String[0]);
  }

  /**
   * @param fieldNamesToSkip
   *     Names of fields not to test the getter of. A name applies to every class this tester runs on.
   */
  public GetterTester(String... fieldNamesToSkip) {
    fieldSelector = new FieldSelector(getClass(), fieldNamesToSkip);
  }

  public void run(final PojoClass pojoClass) {
    Violations.run(this, pojoClass);
  }

  public void run(final PojoClass pojoClass, final Violations violations) {
    RandomSource.reseed(pojoClass.getClazz());
    final Object classInstance = InstanceFactory.getLeastCompleteInstance(pojoClass);
    ConstructorBindings constructorBindings = null;

    for (final PojoField fieldEntry : fieldSelector.fieldsToTest(pojoClass)) {
      if (!fieldEntry.hasGetter()) {
        LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] has no getter skipping", fieldEntry);
        continue;
      }

      ConstructorBinding binding = null;
      if (fieldEntry.isFinal() && !fieldEntry.isStatic()) {
        if (constructorBindings == null)
          constructorBindings = ConstructorBinder.bindFinalFields(pojoClass);
        binding = constructorBindings.get(fieldEntry);
      }

      try {
        if (binding != null)
          testOnTwoInstances(binding, fieldEntry);
        else if (fieldEntry.isFinal())
          affirmGetterReturns(fieldEntry.get(classInstance), classInstance, fieldEntry, "");
        else
          testWithTwoValues(classInstance, fieldEntry);
      } catch (AssertionError failure) {
        violations.add(failure);
      }
    }
  }

  /**
   * A non-final field gets two random values that differ written to it, one after the other on the same instance, so
   * a getter that returns a value of its own, or another field's, fails for one of them; so does one that returns
   * what it kept from an earlier call. A type no second value can be made of, as an enum with one constant, is tested
   * with the one.
   */
  private void testWithTwoValues(final Object classInstance, final PojoField fieldEntry) {
    final Object value = RandomFactory.getRandomValue(fieldEntry);
    final Object other = DifferentValues.randomOtherThan(fieldEntry, value);

    fieldEntry.set(classInstance, value);
    affirmGetterReturns(value, classInstance, fieldEntry, "");
    if (other != null) {
      fieldEntry.set(classInstance, other);
      affirmGetterReturns(other, classInstance, fieldEntry, AccessorHint.SECOND_ON_THE_SAME_INSTANCE);
    }
  }

  /**
   * A final field keeps the value it was constructed with, never a reflective write: the getter is tested on two
   * instances built through the constructor argument the field is assigned from. The second is built from the first's
   * arguments with another value for that one argument, again until the field differs, so a getter that returns
   * another field fails on one of them. The first alone is tested when the argument has no other value, or when the
   * constructor refuses every other value tried or gives the field the same value for each. The getter is judged
   * against the field's own value, since a constructor may normalise the argument, as min, max or a clamp do, and
   * still keep it unchanged for the random values the binding was found with.
   */
  private void testOnTwoInstances(final ConstructorBinding binding, final PojoField fieldEntry) {
    final String builtThrough = " built through " + binding;
    final Object[] arguments = binding.newArguments();
    final Object instance = binding.newInstance(arguments);
    final Object value = fieldEntry.get(instance);
    affirmGetterReturns(value, instance, fieldEntry, builtThrough);

    final Object other = instanceWithAnotherValue(binding, fieldEntry, arguments, value);
    if (other != null)
      affirmGetterReturns(fieldEntry.get(other), other, fieldEntry, builtThrough);
  }

  private static Object instanceWithAnotherValue(final ConstructorBinding binding, final PojoField fieldEntry,
                                                 final Object[] arguments, final Object value) {
    final int index = binding.getParameterIndex();
    final PojoParameter parameter = binding.getConstructor().getPojoParameters().get(index);
    for (int attempt = 0; attempt < DifferentValues.ATTEMPTS; attempt++) {
      final Object[] otherArguments = arguments.clone();
      otherArguments[index] = DifferentValues.randomOtherThan(parameter, arguments[index]);
      if (otherArguments[index] == null)
        return null;

      final Object other;
      try {
        other = binding.newInstance(otherArguments);
      } catch (RuntimeException refused) {
        continue;
      }
      if (!DifferentValues.areEqual(fieldEntry.get(other), value))
        return other;
    }
    return null;
  }

  private void affirmGetterReturns(final Object value, final Object instance, final PojoField fieldEntry,
                                   final String how) {
    SameInstanceIdentityHandlerStub.registerIdentityHandlerStubForValue(value);
    try {
      LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]{2}", fieldEntry,
          safeToString(value), how);

      String message = "Getter returned non equal value for field=[" + fieldEntry + "]" + how;
      AccessorHint.GETTER.affirmEquals(message, fieldEntry, value, fieldEntry.invokeGetter(instance));
    } finally {
      SameInstanceIdentityHandlerStub.unregisterIdentityHandlerStubForValue(value);
    }
  }
}
