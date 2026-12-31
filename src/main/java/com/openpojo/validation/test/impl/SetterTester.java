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

import java.util.Collection;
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
import com.openpojo.validation.internal.ViolationReport;
import com.openpojo.validation.internal.utils.SameInstanceIdentityHandlerStub;
import com.openpojo.validation.test.Tester;

import static com.openpojo.validation.internal.utils.ToStringHelper.safeToString;

/**
 * Test the setter and ensure it sets the field being tested if and only if a Setter method was defined. A setter that
 * returns another instance of the class without setting the value on its own, a wither, must return one with the value,
 * and its own instance must keep the value it had; no other field of either is compared.
 * Each setter is called with two random values that differ, on the same instance, so one that stores nothing, or
 * stores a value of its own, fails whatever the field held before. The value the field holds goes first, when it is
 * one of the two, so a setter that only switches a flag one way passes on every run, and one that flips its field
 * fails on every run. A second value the setter refuses on that instance, by throwing or by keeping the first, as a
 * setter that may be called once does, is given to it once more on a fresh instance, where it must take it. A static
 * field is the exception, since a fresh instance shares it: a setter of it that may be called once fails, and one that
 * only switches a flag one way fails once the flag is switched.
 * A wither's first value may be the one its instance holds, which shows nothing: once its second value shows a
 * wither, the instance its first call returned must hold the first value.
 * A type no second value can be made of, as an enum with one constant, is tested with the one.
 * A setter that fails is told what it did: it changed another field of the class to the value, changed none of them
 * to it, or changed its own field to another value than the one it was given.
 * An abstract class's setters are tested on the instance they were called on. A failing wither gets no hint about
 * ValidatorBuilder.withAccessorsCheckedByBytecode(): the copy it makes counts as writing the field, so it keeps it.
 *
 * @author oshoukry
 */
public class SetterTester implements Tester {
  private static final String SECOND_ON_A_FRESH_INSTANCE = ", the second value given again on a fresh instance";
  private static final String FIRST_ON_THAT_FRESH_INSTANCE = ", the first value given after it on that fresh instance";
  private static final int UNKNOWN_SIZE = -1;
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
        final Object drawn = RandomFactory.getRandomValue(fieldEntry);
        final Object drawnNext = DifferentValues.randomOtherThan(fieldEntry, drawn);
        try {
          // The value the field holds goes first, when it is one of the two: a setter must keep it, then take the
          // other. What the held value's equals() throws is the field's failure, as it is when the setter is tested.
          final boolean nextIsHeld = drawn != null && drawnNext != null
              && DifferentValues.areEqual(fieldEntry.get(classInstance), drawnNext);
          final Object value = nextIsHeld ? drawnNext : drawn;
          final Object other = nextIsHeld ? drawn : drawnNext;
          final Object copy = testWithValue(pojoClass, classInstance, fieldEntry, value, "", null);
          if (other != null)
            testWithASecondValue(pojoClass, classInstance, fieldEntry, other, new FirstCall(value, copy));
        } catch (AssertionError failure) {
          violations.add(failure);
        }
      } else {
        LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] has no setter skipping", fieldEntry);
      }
    }
  }

  /**
   * What the setter throws for the second value says it was the second, as a failed compare does.
   */
  private void testWithASecondValue(final PojoClass pojoClass, final Object classInstance, final PojoField fieldEntry,
                                    final Object value, final FirstCall first) {
    try {
      testWithValue(pojoClass, classInstance, fieldEntry, value, AccessorHint.SECOND_ON_THE_SAME_INSTANCE, first);
    } catch (ReflectionException thrown) {
      throw ReflectionException.getInstance(thrown.getMessage() + AccessorHint.SECOND_ON_THE_SAME_INSTANCE, thrown);
    }
  }

  /**
   * Calls the setter with the value and affirms what it did, as a setter or as a wither.
   * <br>
   * The second value goes to the instance that holds the first. A setter that refuses it there, by throwing or by
   * leaving the first value in its field, as one that may be called once does, is given it once more on a fresh
   * instance, and passes if it takes it there, as takesOnAFreshInstance(..) says. If it does not, what it did
   * on the first instance is its failure. A setter that changed its field to anything but the first value did not
   * refuse, and fails.
   * <br>
   * A wither does not set the value on its own instance, so a first value that instance held already looked like a
   * setter's. Once the second value shows a wither, the instance the first call returned must hold the first value.
   *
   * @param which
   *     What follows the field in the log line and in a failure, to say which call this is; empty for the first.
   * @param first
   *     What the first call was given and what it returned, when this is the second on the same instance; null
   *     when it is the first on its instance.
   * @return the other instance of the class the setter returned, as a wither's copy, or null when it returned none.
   */
  private Object testWithValue(final PojoClass pojoClass, final Object classInstance, final PojoField fieldEntry,
                               final Object value, final String which, final FirstCall first) {
    final SameInstanceIdentityHandlerStub stub = SameInstanceIdentityHandlerStub.registerFor(value);
    try {
      LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]{2}",
          fieldEntry, safeToString(value), which);

      final Map<String, Object> valuesBefore = declaredValues(pojoClass, classInstance);
      final Object before = fieldEntry.get(classInstance);
      final int sizeBefore = sizeOf(before, UNKNOWN_SIZE);
      final Object returned;
      try {
        returned = fieldEntry.getSetter().invoke(classInstance, value);
      } catch (ReflectionException refused) {
        if (first != null && takesOnAFreshInstance(pojoClass, fieldEntry, value, first))
          return null;
        throw refused;
      }
      final Object after = fieldEntry.get(classInstance);
      final Object copy = isAnotherInstance(pojoClass, classInstance, returned, before, value) ? returned : null;

      if (!holds(after, value) && copy != null) {
        Affirm.affirmEquals(SeededMessage.of("Wither test failed, non equal value on the instance it returned for"
            + " field=[" + fieldEntry + "]" + which), value, fieldEntry.get(copy));
        Affirm.affirmEquals(SeededMessage.of("Wither test failed, the instance it was called on changed for"
            + " field=[" + fieldEntry + "]" + which), before, after);
        if (first != null && first.copy != null)
          Affirm.affirmEquals(SeededMessage.of("Wither test failed, non equal value on the instance it returned for"
              + " field=[" + fieldEntry + "]"), first.value, fieldEntry.get(first.copy));
      } else {
        final boolean refusedHereAndTakenOnAFreshInstance = keptTheFirstValue(after, value, first, sizeBefore)
            && takesOnAFreshInstance(pojoClass, fieldEntry, value, first);
        if (!refusedHereAndTakenOnAFreshInstance)
          AccessorHint.SETTER.affirmEquals("Setter test failed, non equal value for field=[" + fieldEntry + "]"
              + which, fieldEntry, value, fieldEntry.get(classInstance), () -> ": ["
              + fieldEntry.getSetter().getName() + "(..)] "
              + whatTheSetterDid(fieldEntry, valuesBefore, declaredValues(pojoClass, classInstance), value));
      }
      return copy;
    } finally {
      stub.unregister();
    }
  }

  /**
   * @return true when the setter left its second value out of the field, which still holds the first. A collection
   * or a map that is the first value and has grown or shrunk was not kept: the setter added to what it was given
   * first, and the field equals the first value only because it is that object. If either size could not be read,
   * the equality check is the evidence that the field still holds the first value.
   */
  private static boolean keptTheFirstValue(final Object after, final Object value, final FirstCall first,
                                           final int sizeBefore) {
    return first != null && !holds(after, value) && DifferentValues.areEqual(after, first.value)
        && (sizeBefore == UNKNOWN_SIZE || sizeOf(after, sizeBefore) == sizeBefore);
  }

  /**
   * @return the collection or map size, the fallback if its size is unavailable, or zero for other values.
   */
  private static int sizeOf(final Object held, final int fallback) {
    try {
      if (held instanceof Collection)
        return ((Collection<?>) held).size();
      if (held instanceof Map)
        return ((Map<?, ?>) held).size();
      return 0;
    } catch (RuntimeException unavailable) {
      return fallback;
    }
  }

  /**
   * Gives the second value the setter refused to fresh instances of the class, one of each kind:
   * <br>
   * One that does not hold the value must take it, as a setter that may be called once does on its first call.
   * <br>
   * One that holds the value already, as an instance whose constructor took it as a random argument, must keep it
   * and then take the first value: the two values in the order that instance asks for. A setter that switches a flag
   * one way shows there what an instance built with the flag set cannot.
   * <br>
   * Instances are made until one of each kind was tried, as often as a second value is drawn. A static field is the
   * same on every instance, so a fresh one gives its setter no other answer.
   *
   * @return true when the setter passes on one of them. When it passes on none, or no instance can be made, the log
   * says why and the failure on the first instance stands.
   */
  private boolean takesOnAFreshInstance(final PojoClass pojoClass, final PojoField fieldEntry, final Object value,
                                        final FirstCall first) {
    boolean triedOneThatHoldsIt = false;
    boolean triedOneThatDoesNot = false;
    try {
      for (int attempt = 0; attempt < DifferentValues.ATTEMPTS && !(triedOneThatHoldsIt && triedOneThatDoesNot);
           attempt++) {
        final Object fresh = InstanceFactory.getLeastCompleteInstance(pojoClass);
        final boolean holdsIt = DifferentValues.areEqual(fieldEntry.get(fresh), value);
        if (holdsIt ? triedOneThatHoldsIt : triedOneThatDoesNot)
          continue;
        triedOneThatHoldsIt |= holdsIt;
        triedOneThatDoesNot |= !holdsIt;
        if (takesOn(fresh, holdsIt, pojoClass, fieldEntry, value, first))
          return true;
      }
    } catch (RuntimeException cannotBeMade) {
      LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] was not given its second value again: a fresh"
          + " instance could not be made, [{1}]", fieldEntry, ViolationReport.describe(cannotBeMade));
    }
    return false;
  }

  /**
   * @return true when the fresh instance takes the second value, or, holding it already, keeps it and takes the
   * first value after it.
   */
  private boolean takesOn(final Object fresh, final boolean holdsIt, final PojoClass pojoClass,
                          final PojoField fieldEntry, final Object value, final FirstCall first) {
    try {
      testWithValue(pojoClass, fresh, fieldEntry, value, SECOND_ON_A_FRESH_INSTANCE, null);
      if (holdsIt)
        testWithValue(pojoClass, fresh, fieldEntry, first.value, FIRST_ON_THAT_FRESH_INSTANCE, null);
      return true;
    } catch (AssertionError | RuntimeException refusedThereToo) {
      LoggerFactory.getLogger(this.getClass()).debug("Field [{0}] did not take its second value on a fresh instance"
          + " that {1}: [{2}]", fieldEntry, holdsIt ? "held it already" : "did not hold it",
          ViolationReport.describe(refusedThereToo));
      return false;
    }
  }

  /**
   * What the second call needs of the first: the value it was given, and the other instance of the class it returned.
   */
  private static final class FirstCall {
    private final Object value;
    private final Object copy;

    private FirstCall(final Object value, final Object copy) {
      this.value = value;
      this.copy = copy;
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
