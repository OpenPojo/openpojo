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
import com.openpojo.reflection.impl.PojoMethodFactory;
import com.openpojo.registry.ScopedConfiguration;
import com.openpojo.validation.Violations;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.utils.SameInstanceIdentityHandlerStub;
import com.openpojo.validation.utils.ValidationHelper;

import static com.openpojo.validation.utils.ToStringHelper.safeToString;

/**
 * Test the setter and ensure it sets the field being tested if and only if a Setter method was defined. A setter that
 * returns another instance of the class, a wither, must return one with the value and leave its own instance alone.
 * An abstract class's setters are tested on the instance they were called on.
 *
 * @author oshoukry
 */
public class SetterTester implements Tester {
  private final FieldSelector fieldSelector;

  public SetterTester() {
    this(new String[0]);
  }

  /**
   * @param fieldNamesToSkip
   *     Names of fields not to test the setter of. A name applies to every class this tester runs on.
   */
  public SetterTester(String... fieldNamesToSkip) {
    fieldSelector = new FieldSelector(getClass(), fieldNamesToSkip);
  }

  public void run(final PojoClass pojoClass) {
    Violations.run(this, pojoClass);
  }

  public void run(final PojoClass pojoClass, final Violations violations) {
    final Object classInstance = ValidationHelper.getBasicInstance(pojoClass);
    for (final PojoField fieldEntry : fieldSelector.fieldsToTest(pojoClass)) {
      if (fieldEntry.hasSetter()) {
        final Object value;

        value = RandomFactory.getRandomValue(fieldEntry);

        SameInstanceIdentityHandlerStub.registerIdentityHandlerStubForValue(value);
        try {
          LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]",
              fieldEntry, safeToString(value));

          final Object before = fieldEntry.get(classInstance);
          final Object returned = fieldEntry.getSetter().invoke(classInstance, value);

          if (isAnotherInstance(pojoClass, classInstance, returned, before, value)) {
            affirmEquals("Wither test failed, non equal value on the instance it returned for field=[" + fieldEntry
                + "]", fieldEntry, value, fieldEntry.get(returned));
            Affirm.affirmEquals(SeededMessage.of("Wither test failed, the instance it was called on changed for"
                + " field=[" + fieldEntry + "]"), before, fieldEntry.get(classInstance));
          } else {
            affirmEquals("Setter test failed, non equal value for field=[" + fieldEntry + "]", fieldEntry, value,
                fieldEntry.get(classInstance));
          }
        } catch (AssertionError failure) {
          violations.add(failure);
        } finally {
          SameInstanceIdentityHandlerStub.unregisterIdentityHandlerStubForValue(value);
        }
      } else {
        LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] has no setter skipping", fieldEntry);
      }
    }
  }

  /**
   * The hint is worked out only when the value differs.
   */
  private static void affirmEquals(String message, PojoField fieldEntry, Object expected, Object actual) {
    try {
      Affirm.affirmEquals(SeededMessage.of(message), expected, actual);
    } catch (AssertionError failure) {
      Affirm.affirmEquals(SeededMessage.of(message + hint(fieldEntry)), expected, actual);
      throw failure;
    }
  }

  /**
   * A setter that never writes its field, setSize(int) that trims a list, is taken as its setter unless the validator
   * checks accessors by bytecode. A method named after the field is taken even without set.
   */
  private static String hint(final PojoField fieldEntry) {
    final String setter = fieldEntry.getSetter().getName();
    final boolean checkedByBytecode = ScopedConfiguration.currentlyChecksAccessorsByBytecode();
    final String option = "validate with ValidatorBuilder.withAccessorsCheckedByBytecode(), which passes over a setter"
        + " that never writes its field; a setter it passes over leaves the field without one, which only"
        + " SetterMustExistRule reports";
    if (!PojoMethodFactory.isSetterNamedAfterTheField(fieldEntry))
      return checkedByBytecode ? "" : ". If [" + setter + "(..)] is not the setter of field [" + fieldEntry.getName()
          + "], " + option;
    final String setX = "set" + Character.toUpperCase(setter.charAt(0)) + setter.substring(1);
    if (!checkedByBytecode)
      return ". [" + setter + "(..)] is named after the field, so it was taken as its setter: if it is not, add " + setX
          + "(..), or " + option;
    final PojoMethod passedOver = PojoMethodFactory.setterPassedOverByBytecode(fieldEntry);
    if (passedOver != null)
      return ". [" + setter + "(..)] is named after the field and writes it, so it was taken as its setter; ["
          + passedOver.getName() + "(..)] was passed over: it never writes the field";
    return ". [" + setter + "(..)] is named after the field and writes it, so it was taken as its setter: if it is not,"
        + " add " + setX + "(..)";
  }

  /**
   * A setter that returns another instance of the class is a wither: it leaves the instance it was called on alone and
   * returns a copy with the value. A fluent setter returns the instance itself, and the setter of a field of the
   * class's own type may return the value it was given or the one it replaced. An abstract class has no withers: its
   * instance is a generated subclass whose abstract methods, as the self() of a builder, return a random instance.
   */
  private static boolean isAnotherInstance(PojoClass pojoClass, Object classInstance, Object returned, Object before,
                                           Object value) {
    return !pojoClass.isAbstract() && returned != null && returned != classInstance && returned != before
        && returned != value && pojoClass.getClazz().isInstance(returned);
  }
}
