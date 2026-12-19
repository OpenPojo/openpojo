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
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.ConstructorBinder;
import com.openpojo.reflection.construct.ConstructorBinding;
import com.openpojo.reflection.construct.ConstructorBindings;
import com.openpojo.reflection.impl.PojoMethodFactory;
import com.openpojo.registry.ScopedConfiguration;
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

      Object instance = classInstance;
      String builtThrough = "";
      if (fieldEntry.isFinal() && !fieldEntry.isStatic()) {
        if (constructorBindings == null)
          constructorBindings = ConstructorBinder.bindFinalFields(pojoClass);

        final ConstructorBinding binding = constructorBindings.get(fieldEntry);
        if (binding != null) {
          instance = binding.newInstance();
          builtThrough = " built through " + binding;
        }
      }
      try {
        testOnInstance(instance, fieldEntry, builtThrough);
      } catch (AssertionError failure) {
        violations.add(failure);
      }
    }
  }

  /**
   * A non-final field gets a random value written to it. A final field keeps the value it was constructed with, never
   * a reflective write: a fresh one when the instance was built through the constructor argument the field is assigned
   * from. The getter is judged against the field's own value, since a constructor may normalise the argument, as min,
   * max or a clamp do, and still keep it unchanged for the random values the binding was found with.
   */
  private void testOnInstance(final Object classInstance, final PojoField fieldEntry, final String builtThrough) {
    Object value = fieldEntry.get(classInstance);

    if (!fieldEntry.isFinal()) {
      value = RandomFactory.getRandomValue(fieldEntry);
      fieldEntry.set(classInstance, value);
    }

    SameInstanceIdentityHandlerStub.registerIdentityHandlerStubForValue(value);
    try {
      LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]{2}", fieldEntry,
          safeToString(value), builtThrough);

      String message = "Getter returned non equal value for field=[" + fieldEntry + "]" + builtThrough
          + hint(fieldEntry);
      Affirm.affirmEquals(SeededMessage.of(message), value, fieldEntry.invokeGetter(classInstance));
    } finally {
      SameInstanceIdentityHandlerStub.unregisterIdentityHandlerStubForValue(value);
    }
  }

  /**
   * A getter that never reads its field, size() or getSize() that counts a list's items, is taken as its getter unless
   * the validator checks accessors by bytecode. A method named after the field is taken even without get or is.
   */
  private static String hint(final PojoField fieldEntry) {
    if (fieldEntry.getDeclaringPojoClass().isRecord())
      return "";
    final String getter = fieldEntry.getGetter().getName();
    final boolean checkedByBytecode = ScopedConfiguration.currentlyChecksAccessorsByBytecode();
    final String option = "validate with ValidatorBuilder.withAccessorsCheckedByBytecode(), which passes over a getter"
        + " that never reads its field; a getter it passes over leaves the field without one, which only"
        + " GetterMustExistRule reports";
    if (!PojoMethodFactory.isGetterNamedAfterTheField(fieldEntry))
      return checkedByBytecode ? "" : ". If [" + getter + "()] is not the getter of field [" + fieldEntry.getName()
          + "], " + option;
    final String capitalized = Character.toUpperCase(getter.charAt(0)) + getter.substring(1);
    if (!checkedByBytecode)
      return ". [" + getter + "()] is named after the field, so it was taken as its getter: if it is not, add get"
          + capitalized + "(), or " + option;
    final String passedOver = getterOfTheFieldsType(fieldEntry, capitalized);
    if (passedOver != null)
      return ". [" + getter + "()] is named after the field and reads it, so it was taken as its getter; ["
          + passedOver + "()] was passed over: it never reads the field";
    return ". [" + getter + "()] is named after the field and reads it, so it was taken as its getter: if it is not,"
        + " add get" + capitalized + "()";
  }

  /**
   * @return the name of the isX() or getX() of the field's class that could have been the getter, by its name and type,
   * but was passed over, or null.
   */
  private static String getterOfTheFieldsType(final PojoField fieldEntry, final String capitalized) {
    final Class<?> type = fieldEntry.getType();
    final boolean isBoolean = type == boolean.class || type == Boolean.class;
    for (String name : isBoolean ? new String[] { "is" + capitalized, "get" + capitalized }
        : new String[] { "get" + capitalized }) {
      final PojoMethod method = PojoMethodFactory.getMethod(fieldEntry.getDeclaringPojoClass().getClazz(), name);
      if (method != null && method.getReturnType().isAssignableFrom(type))
        return name;
    }
    return null;
  }
}
