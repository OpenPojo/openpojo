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

import java.util.LinkedHashMap;
import java.util.Map;

import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.validation.Violations;
import com.openpojo.validation.internal.Affirm;
import com.openpojo.validation.internal.utils.SameInstanceIdentityHandlerStub;
import com.openpojo.validation.test.Tester;

import static com.openpojo.validation.internal.utils.ToStringHelper.safeToString;

/**
 * Test the setter and ensure it sets the field being tested if and only if a Setter method was defined. A setter that
 * returns another instance of the class without setting the value on its own, a wither, must return one with the value
 * and leave its own instance alone.
 * Each setter is called with two random values that differ, on the same instance, so one that stores nothing, or
 * stores a value of its own, fails whatever the field held before; so does one that refuses or ignores a second call.
 * A type no second value can be made of, as an enum with one constant, is tested with the one.
 * A setter that fails is told what it did: it changed another field of the class to the value, changed none of them
 * to it, or changed its own field to another value than the one it was given.
 * An abstract class's setters are tested on the instance they were called on. A failing wither gets no hint about
 * ValidatorBuilder.withAccessorsCheckedByBytecode(): the copy it makes counts as writing the field, so it keeps it.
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
    RandomSource.reseed(pojoClass.getClazz());
    final Object classInstance = InstanceFactory.getLeastCompleteInstance(pojoClass);
    for (final PojoField fieldEntry : fieldSelector.fieldsToTest(pojoClass)) {
      if (fieldEntry.hasSetter()) {
        final Object value = RandomFactory.getRandomValue(fieldEntry);
        final Object other = DifferentValues.randomOtherThan(fieldEntry, value);
        try {
          testWithValue(pojoClass, classInstance, fieldEntry, value, "");
          if (other != null)
            testWithASecondValue(pojoClass, classInstance, fieldEntry, other);
        } catch (AssertionError failure) {
          violations.add(failure);
        }
      } else {
        LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] has no setter skipping", fieldEntry);
      }
    }
  }

  /**
   * What the setter throws for the second value says it was the second, as a failed compare does: a setter that may
   * be called once throws here only.
   */
  private void testWithASecondValue(final PojoClass pojoClass, final Object classInstance, final PojoField fieldEntry,
                                    final Object value) {
    try {
      testWithValue(pojoClass, classInstance, fieldEntry, value, AccessorHint.SECOND_ON_THE_SAME_INSTANCE);
    } catch (ReflectionException thrown) {
      throw ReflectionException.getInstance(thrown.getMessage() + AccessorHint.SECOND_ON_THE_SAME_INSTANCE, thrown);
    }
  }

  private void testWithValue(final PojoClass pojoClass, final Object classInstance, final PojoField fieldEntry,
                             final Object value, final String which) {
    SameInstanceIdentityHandlerStub.registerIdentityHandlerStubForValue(value);
    try {
      LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]{2}",
          fieldEntry, safeToString(value), which);

      final Map<String, Object> valuesBefore = declaredValues(pojoClass, classInstance);
      final Object before = fieldEntry.get(classInstance);
      final Object returned = fieldEntry.getSetter().invoke(classInstance, value);
      final Object after = fieldEntry.get(classInstance);

      if (!holds(after, value) && isAnotherInstance(pojoClass, classInstance, returned, before, value)) {
        Affirm.affirmEquals(SeededMessage.of("Wither test failed, non equal value on the instance it returned for"
            + " field=[" + fieldEntry + "]" + which), value, fieldEntry.get(returned));
        Affirm.affirmEquals(SeededMessage.of("Wither test failed, the instance it was called on changed for"
            + " field=[" + fieldEntry + "]" + which), before, after);
      } else {
        AccessorHint.SETTER.affirmEquals("Setter test failed, non equal value for field=[" + fieldEntry + "]" + which,
            fieldEntry, value, fieldEntry.get(classInstance), () -> ": [" + fieldEntry.getSetter().getName() + "(..)] "
                + whatTheSetterDid(fieldEntry, valuesBefore, declaredValues(pojoClass, classInstance), value));
      }
    } finally {
      SameInstanceIdentityHandlerStub.unregisterIdentityHandlerStubForValue(value);
    }
  }

  /**
   * What a setter that did not store its value did, for its failure to say, in terms of what the fields held
   * before the call and hold after it. A field that holds the value now, and did not before, was changed to it:
   * setCity(..) that writes street. A field that held the value already was not changed to it, whether the setter
   * wrote it there again or not, so it is not named. Neither is a field whose object the setter changed and kept:
   * the object is the same before and after, so what it held before is not known.
   */
  private static String whatTheSetterDid(final PojoField fieldEntry, final Map<String, Object> valuesBefore,
                                         final Map<String, Object> valuesAfter, final Object value) {
    final String tested = fieldEntry.getName();
    if (!DifferentValues.areEqual(valuesAfter.get(tested), valuesBefore.get(tested)))
      return "changed its field to another value than the one it was given";
    for (final Map.Entry<String, Object> field : valuesAfter.entrySet())
      if (isTheValue(field.getValue(), value) && !isTheValue(valuesBefore.get(field.getKey()), value))
        return "changed field [" + field.getKey() + "] to the value instead";
    return "changed no field its class declares to the value";
  }

  /**
   * @return true when the field holds an object of a class the value is of, and equal to it. A field of another type
   * is not asked: its equals() may refuse the value, and the setter's failure is the one to report.
   */
  private static boolean isTheValue(final Object held, final Object value) {
    return held != null && held.getClass().isInstance(value) && DifferentValues.areEqual(held, value);
  }

  /**
   * The value of each field the class declares, by the field's name. A field that cannot be reached is left out, so
   * it fails no setter that is right: the tester reads it for this only.
   */
  private static Map<String, Object> declaredValues(final PojoClass pojoClass, final Object classInstance) {
    final Map<String, Object> values = new LinkedHashMap<String, Object>();
    for (final PojoField field : pojoClass.getPojoFields())
      if (field.isAccessible())
        values.put(field.getName(), field.get(classInstance));
    return values;
  }

  /**
   * A setter that returns another instance of the class, and does not set the value on the instance it was called on,
   * is a wither: it returns a copy with the value. A setter that sets the value on its own instance is a setter,
   * whatever it returns, as a node's setParent(..) may return its root. A fluent setter returns the instance itself,
   * and the setter of a field of the class's own type may return the value it was given or the one it replaced. An
   * abstract class has no withers: its instance is a generated subclass whose abstract methods, as the self() of a
   * builder, return a random instance.
   */
  private static boolean holds(Object fieldValue, Object value) {
    return fieldValue == value || fieldValue != null && fieldValue.equals(value);
  }

  private static boolean isAnotherInstance(PojoClass pojoClass, Object classInstance, Object returned, Object before,
                                           Object value) {
    return !pojoClass.isAbstract() && returned != null && returned != classInstance && returned != before
        && returned != value && pojoClass.getClazz().isInstance(returned);
  }
}
