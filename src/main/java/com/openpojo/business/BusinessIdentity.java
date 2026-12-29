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

package com.openpojo.business;

import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.business.identity.IdentityHandler;
import com.openpojo.business.internal.identity.DefaultIdentityHandler;
import com.openpojo.business.internal.utils.BusinessIdentityUtils;
import com.openpojo.business.internal.utils.OnePassIdentity;

/**
 * This is the entry point and the main class to use for all your business evaluation, hashCode generation,
 * as well as toString rendering.
 *
 * <br>
 * This class was created to simplify the entry into the business package and is ready for use without writing any code.
 * Simply configure your POJOs with {@link com.openpojo.business.annotation.BusinessKey} annotation, and then delegate
 * your equals and hashCode methods.
 * <br>
 * The toString method can be called even if your POJOs aren't configured with a BusinessKey, it is simply an easy way
 * to print in clean normalized way every field the class declares, static ones too, and none it inherits.
 * <br>
 *
 * <strong>Note:</strong><br>
 * All calls to areEqual &amp; getHashCode validate the objects: an object a registered handler takes by a call to
 * that handler's {@link com.openpojo.business.identity.IdentityHandler#validate(Object)}, any other by the built-in
 * rules.<br>
 * A {@link com.openpojo.business.exception.BusinessException} will be thrown if the objects don't pass business validation.
 * <br>
 * A key's own {@code equals} or {@code hashCode} may run before what is missing has been found, and what it throws
 * then comes out as it is: an object that reaches itself through one of its keys gives a {@link StackOverflowError},
 * also when a key after that one is missing.
 *
 * @author oshoukry
 */
public final class BusinessIdentity {
  /** Takes what no registered handler takes; {@link OnePassIdentity} does its two steps in one (#288). */
  private static final IdentityHandler BUILT_IN = DefaultIdentityHandler.getInstance();

  /**
   * This method is responsibly for handling equality between two objects.
   *
   * @param first
   *     The first object to compare with.
   * @param second
   *     The second object to compare with.
   * @return True if both objects are equal, false otherwise.  if either of those objects is null, equality is false.
   */
  public static boolean areEqual(final Object first, final Object second) {
    if (first == null || second == null || !BusinessIdentityUtils.sameClass(first, second)) {
      return false;
    }

    final IdentityHandler firstHandler = IdentityFactory.getIdentityHandler(first);
    final IdentityHandler secondHandler = IdentityFactory.getIdentityHandler(second);
    if (firstHandler == BUILT_IN && secondHandler == BUILT_IN)
      return OnePassIdentity.areEqual(first, second);

    firstHandler.validate(first);
    secondHandler.validate(second);
    return firstHandler.areEqual(first, second);
  }

  /**
   * This method handles generation of the hashCode for a given object.
   *
   * @param object
   *     Object to generate hashCode for.
   * @return Generated hash code.
   */
  public static int getHashCode(final Object object) {
    final IdentityHandler handler = IdentityFactory.getIdentityHandler(object);
    if (handler == BUILT_IN)
      return OnePassIdentity.getHashCode(object);

    handler.validate(object);
    return handler.generateHashCode(object);
  }

  /**
   * Renders an object as text: every field its class declares, static ones too, and none it inherits. Write your
   * own {@code toString} for a class with a field that is secret.
   * <br>
   * An object is printed in full once a call. Where a field leads to an object the call has already printed, or is
   * printing, that object is shown as its class name and hash alone, {@code com.example.Money [@1b2c: ...]}, so a
   * constant of the class's own type, or two objects that hold each other, do not loop. The text of an object
   * therefore depends on what the call printed before it: taken while another object is being printed it may be
   * the short form, so do not keep it.
   * <br>
   * An object a registered {@link IdentityHandler} takes is rendered by that handler instead.
   *
   * @param instance
   *     The object to render.
   * @return The object's class name and each of those fields with its value; {@code "null"} for null.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     When the JDK does not let OpenPojo read a field, as for a JDK class such as {@code String} from JDK 16.
   */
  public static String toString(final Object instance) {
    return IdentityFactory.getIdentityHandler(instance).toString(instance);
  }

  private BusinessIdentity() {
    throw new UnsupportedOperationException(BusinessIdentity.class.getName() + " should not be constructed!");
  }
}
