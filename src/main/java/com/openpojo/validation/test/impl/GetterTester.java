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
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.validation.Violations;
import com.openpojo.validation.internal.ViolationReport;
import com.openpojo.validation.internal.utils.SameInstanceIdentityHandlerStub;
import com.openpojo.validation.test.Tester;

import static com.openpojo.validation.internal.utils.ToStringHelper.safeToString;

/**
 * Test the getter and ensure it retrieves from the field being tested if and only if it has a getter defined.
 * The getter of a field that is not final is read for two random values of the field that differ, so one that returns
 * a value of its own, or another field's, fails whatever it returns; a type no second value can be made of, as an enum
 * with one constant, is tested with the one.
 * <br>
 * A final field is never written: its getter is read on the least complete instance of the class and on the most
 * complete one, as {@link InstanceFactory} makes them, so its two values are what the two constructors give the field,
 * and they can be the same. When the constructor with the most parameters cannot be called with random values, as one
 * that checks its arguments may refuse them, the getters of the final fields are tested on the least complete instance
 * alone and a warning says so.
 *
 * @author oshoukry
 */
public class GetterTester implements Tester {
  private static final String ON_THE_MOST_COMPLETE_INSTANCE =
      " on the instance built through the constructor with the most parameters";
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
    Object mostCompleteInstance = null;
    boolean triedTheMostCompleteInstance = false;

    for (final PojoField fieldEntry : fieldSelector.fieldsToTest(pojoClass)) {
      if (!fieldEntry.hasGetter()) {
        LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] has no getter skipping", fieldEntry);
        continue;
      }

      if (fieldEntry.isFinal() && !fieldEntry.isStatic() && !triedTheMostCompleteInstance) {
        mostCompleteInstance = mostCompleteInstanceOrNull(pojoClass);
        triedTheMostCompleteInstance = true;
      }

      try {
        if (!fieldEntry.isFinal())
          testWithTwoValues(classInstance, fieldEntry);
        else if (fieldEntry.isStatic())
          affirmGetterReturns(fieldEntry.get(classInstance), classInstance, fieldEntry, "");
        else
          testOnBothInstances(classInstance, mostCompleteInstance, fieldEntry);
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
   * A final field keeps the value it was constructed with, never a reflective write: the getter is read on the least
   * complete instance and, when there is one, on the most complete instance, so a getter that returns another field
   * fails on the one where the two fields differ. The getter is judged against the field, whatever the constructor
   * made of its argument. What the getter throws on the most complete instance says it was that one, as a failed
   * compare does.
   */
  private void testOnBothInstances(final Object classInstance, final Object mostCompleteInstance,
                                   final PojoField fieldEntry) {
    affirmGetterReturns(fieldEntry.get(classInstance), classInstance, fieldEntry, "");
    if (mostCompleteInstance == null)
      return;

    try {
      affirmGetterReturns(fieldEntry.get(mostCompleteInstance), mostCompleteInstance, fieldEntry,
          ON_THE_MOST_COMPLETE_INSTANCE);
    } catch (ReflectionException thrown) {
      throw ReflectionException.getInstance(thrown.getMessage() + ON_THE_MOST_COMPLETE_INSTANCE, thrown);
    }
  }

  /**
   * @return the most complete instance, or null when its constructor cannot be called with random values: what is
   * thrown then, an {@link OutOfMemoryError} for a size the constructor allocates by included, is logged as a warning
   * with its root cause, and is no failure of the class.
   */
  private Object mostCompleteInstanceOrNull(final PojoClass pojoClass) {
    try {
      return InstanceFactory.getMostCompleteInstance(pojoClass);
    } catch (RuntimeException | OutOfMemoryError refusal) {
      LoggerFactory.getLogger(this.getClass()).warn("The getters of the final fields of [{0}]"
          + " are tested with one value each: its constructor with the most parameters could not be called"
          + " with random values, [{1}]", pojoClass.getClazz().getName(), ViolationReport.describe(refusal));
      return null;
    }
  }

  private void affirmGetterReturns(final Object value, final Object instance, final PojoField fieldEntry,
                                   final String how) {
    final SameInstanceIdentityHandlerStub stub = SameInstanceIdentityHandlerStub.registerFor(value);
    try {
      LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]{2}", fieldEntry,
          safeToString(value), how);

      String message = "Getter returned non equal value for field=[" + fieldEntry + "]" + how;
      AccessorHint.GETTER.affirmEquals(message, fieldEntry, value, fieldEntry.invokeGetter(instance));
    } finally {
      stub.unregister();
    }
  }
}
