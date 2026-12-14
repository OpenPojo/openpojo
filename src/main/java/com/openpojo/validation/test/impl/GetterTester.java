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

package com.openpojo.validation.test.impl;

import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.construct.ConstructorBinder;
import com.openpojo.reflection.construct.ConstructorBinding;
import com.openpojo.reflection.construct.ConstructorBindings;
import com.openpojo.validation.Violations;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.utils.SameInstanceIdentityHandlerStub;
import com.openpojo.validation.utils.ValidationHelper;

import static com.openpojo.validation.utils.ToStringHelper.safeToString;

/**
 * Test the getter and ensure it retrieves from the field being tested if and only if it has a getter defined.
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
    final Object classInstance = ValidationHelper.getBasicInstance(pojoClass);
    ConstructorBindings constructorBindings = null;

    for (final PojoField fieldEntry : fieldSelector.fieldsToTest(pojoClass)) {
      if (!fieldEntry.hasGetter()) {
        LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] has no getter skipping", fieldEntry);
        continue;
      }

      if (fieldEntry.isFinal() && !fieldEntry.isStatic()) {
        if (constructorBindings == null)
          constructorBindings = ConstructorBinder.bindFinalFields(pojoClass);

        final ConstructorBinding binding = constructorBindings.get(fieldEntry);
        if (binding != null) {
          try {
            testThroughConstructor(fieldEntry, binding);
          } catch (AssertionError failure) {
            violations.add(failure);
          }
          continue;
        }
      }
      try {
        testOnInstance(classInstance, fieldEntry);
      } catch (AssertionError failure) {
        violations.add(failure);
      }
    }
  }

  /**
   * A final field gets a fresh value through the constructor argument it is assigned from, never a reflective write.
   * The getter is judged against the field's own value: a constructor may normalise the argument, as min, max or a
   * clamp do, and still keep it unchanged for the random values the binding was found with.
   */
  private void testThroughConstructor(final PojoField fieldEntry, final ConstructorBinding binding) {
    final Object classInstance = binding.newInstance(binding.newArguments());
    final Object value = fieldEntry.get(classInstance);

    SameInstanceIdentityHandlerStub.registerIdentityHandlerStubForValue(value);
    try {
      LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}] passed as {2}", fieldEntry,
          safeToString(value), binding);

      String message = "Getter returned non equal value for field=[" + fieldEntry + "] passed as " + binding;
      Affirm.affirmEquals(SeededMessage.of(message), value, fieldEntry.invokeGetter(classInstance));
    } finally {
      SameInstanceIdentityHandlerStub.unregisterIdentityHandlerStubForValue(value);
    }
  }

  /**
   * A non-final field gets a random value written to it; a final field no constructor argument is assigned to keeps
   * the value it was constructed with.
   */
  private void testOnInstance(final Object classInstance, final PojoField fieldEntry) {
    Object value = fieldEntry.get(classInstance);

    if (!fieldEntry.isFinal()) {
      value = RandomFactory.getRandomValue(fieldEntry);
      fieldEntry.set(classInstance, value);
    }

    SameInstanceIdentityHandlerStub.registerIdentityHandlerStubForValue(value);
    try {
      LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]", fieldEntry,
          safeToString(value));

      Affirm.affirmEquals(SeededMessage.of("Getter returned non equal value for field=[" + fieldEntry + "]"), value,
          fieldEntry.invokeGetter(classInstance));
    } finally {
      SameInstanceIdentityHandlerStub.unregisterIdentityHandlerStubForValue(value);
    }
  }
}
