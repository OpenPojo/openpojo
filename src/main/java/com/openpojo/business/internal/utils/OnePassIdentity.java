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

package com.openpojo.business.internal.utils;

import com.openpojo.business.identity.IdentityHandler;
import com.openpojo.business.internal.cache.BusinessKeyField;
import com.openpojo.business.internal.identity.DefaultIdentityHandler;

/**
 * What the built-in {@link DefaultIdentityHandler} does in two steps, validate and then hash or compare, done in one
 * pass that reads each business key once and allocates nothing itself (#288); reading a primitive key still boxes it.
 * <br>
 * The built-in handler checks every key before it runs any key's own {@code hashCode} or {@code equals}, so a missing
 * key is what it reports. The pass runs a key's code as soon as it reads the key, so it hands over to the built-in
 * handler whenever it cannot answer: a key is missing, no key of a composite group is populated, or the class has no
 * keys. The built-in handler validates the objects and throws what it always has.
 * <br>
 * What a key's own code throws comes out as it is, with nothing validated, also when a key further on is missing
 * (#374). The pass once validated first, so that the missing key was still what was reported. But an object that
 * reaches itself through its keys recurses until the stack overflows, and validating in every call on the way back,
 * with no stack left, ended the JVM on some Windows machines. An object whose key throws and that misses a key is
 * wrong twice: a missing required key that the pass reads before it runs the key's code is what is reported, and
 * otherwise what the key's code throws.
 */
public final class OnePassIdentity {
  private static final IdentityHandler BUILT_IN = DefaultIdentityHandler.getInstance();

  /** What {@link #hashCodeOf(Object)} returns when it has no answer: outside an int's range. */
  private static final long NO_HASH_CODE = Long.MIN_VALUE;

  private static final int UNEQUAL = 0;
  private static final int EQUAL = 1;
  private static final int NOT_COMPARED = 2;

  private OnePassIdentity() {
    throw new UnsupportedOperationException(OnePassIdentity.class.getName() + " should not be constructed!");
  }

  /**
   * The hash code the built-in handler gives an object, or the error it throws, unless a key's own code throws
   * before the pass comes to that error.
   *
   * @param object
   *     The object to hash, which may be null.
   * @return The hash code of the object's business keys.
   */
  public static int getHashCode(final Object object) {
    final long hashCode = hashCodeOf(object);
    if (hashCode != NO_HASH_CODE)
      return (int) hashCode;

    BUILT_IN.validate(object);
    return BUILT_IN.generateHashCode(object);
  }

  /**
   * Whether the built-in handler finds two objects of the same class equal, or the error it throws, unless a key's
   * own code throws before the pass comes to that error.
   * <br>
   * The same instance needs no case of its own: each key gives the same value twice, and values that are the same
   * reference are equal without their {@code equals} being run.
   *
   * @param first
   *     The first object, not null.
   * @param second
   *     The second object, not null and of the first one's class.
   * @return True if every business key of the two objects is equal.
   */
  public static boolean areEqual(final Object first, final Object second) {
    final int comparison = compare(first, second);
    if (comparison != NOT_COMPARED)
      return comparison == EQUAL;

    BUILT_IN.validate(first);
    BUILT_IN.validate(second);
    return BUILT_IN.areEqual(first, second);
  }

  /**
   * Nothing of OpenPojo's may run here once a key's own code has thrown, so this has no {@code catch} and no
   * {@code finally} (#374).
   */
  private static long hashCodeOf(final Object object) {
    if (object == null)
      return NO_HASH_CODE;

    final Object[] keys = BusinessPojoHelper.getBusinessKeyFieldArray(object.getClass());
    int hashCode = 1;
    boolean hasComposite = false;
    boolean composed = false;
    for (Object field : keys) {
      final BusinessKeyField key = (BusinessKeyField) field;
      final Object value = key.get(object);
      if (key.isComposite()) {
        hasComposite = true;
        composed |= value != null;
      } else if (value == null && key.isRequired()) {
        return NO_HASH_CODE;
      }
      hashCode = 31 * hashCode + BusinessIdentityUtils.getValueHashCode(value, key.isCaseSensitive());
    }
    return keys.length == 0 || hasComposite && !composed ? NO_HASH_CODE : hashCode;
  }

  /**
   * As in {@link #hashCodeOf(Object)}, no {@code catch} and no {@code finally} (#374).
   */
  private static int compare(final Object first, final Object second) {
    final Object[] keys = BusinessPojoHelper.getBusinessKeyFieldArray(first.getClass());
    boolean equal = true;
    boolean hasComposite = false;
    boolean firstComposed = false;
    boolean secondComposed = false;
    for (Object field : keys) {
      final BusinessKeyField key = (BusinessKeyField) field;
      final Object firstValue = key.get(first);
      final Object secondValue = key.get(second);
      if (key.isComposite()) {
        hasComposite = true;
        firstComposed |= firstValue != null;
        secondComposed |= secondValue != null;
      } else if ((firstValue == null || secondValue == null) && key.isRequired()) {
        return NOT_COMPARED;
      }
      equal = equal && BusinessIdentityUtils.areValuesEqual(firstValue, secondValue, key.isCaseSensitive());
    }
    if (keys.length == 0 || hasComposite && !(firstComposed && secondComposed))
      return NOT_COMPARED;
    return equal ? EQUAL : UNEQUAL;
  }
}
