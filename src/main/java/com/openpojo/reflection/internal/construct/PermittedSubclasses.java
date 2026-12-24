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

package com.openpojo.reflection.internal.construct;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.runtime.JavaTypes;
import com.openpojo.reflection.java.bytecode.asm.ASMException;

/**
 * A sealed interface or abstract class (Java 17+) is made from one of its permitted subclasses, since the JVM loads no
 * other: neither a generated subclass nor a proxy. The subclass is chosen at random, so the seed repeats the choice.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class PermittedSubclasses {
  private static final Logger LOGGER = LoggerFactory.getLogger(PermittedSubclasses.class);

  /**
   * Makes an instance of one permitted subclass.
   */
  public interface Maker {
    /**
     * @param permittedSubclass a subclass or subinterface the sealed type permits.
     * @return an instance of it.
     */
    Object make(Class<?> permittedSubclass);
  }

  private PermittedSubclasses() {
    throw new UnsupportedOperationException(PermittedSubclasses.class.getName() + " should not be constructed!");
  }

  /**
   * @param type a class, may be null.
   * @return true for a sealed interface or a sealed abstract class; an enum, which is sealed when its constants have
   * bodies, is made from its constants instead.
   */
  public static boolean areNeededFor(final Class<?> type) {
    return type != null && !type.isEnum() && (type.isInterface() || Modifier.isAbstract(type.getModifiers()))
        && JavaTypes.isSealed(type);
  }

  /**
   * Tries the permitted subclasses in a random order and returns the first instance made. A subclass that fails, or
   * that the maker returns null for, as RandomFactory does for a type it is already making, is passed over for the
   * next.
   *
   * @param sealed a type for which {@link #areNeededFor(Class)} is true.
   * @param maker makes an instance of one permitted subclass.
   * @return an instance of one of the permitted subclasses, or null if the maker returned null for every one it did
   * not fail on.
   * @throws ReflectionException naming the sealed type, if none of its permitted subclasses could be made.
   */
  public static Object makeOne(final Class<?> sealed, final Maker maker) {
    final List<Class<?>> permitted = JavaTypes.getPermittedSubclasses(sealed);
    Collections.shuffle(permitted, RandomSource.getRandom());
    final List<RuntimeException> failures = new ArrayList<RuntimeException>();
    boolean madeNull = false;
    for (final Class<?> subclass : permitted) {
      try {
        final Object instance = maker.make(subclass);
        if (instance != null)
          return instance;
        madeNull = true;
      } catch (RuntimeException failure) {
        LOGGER.debug("Passing over permitted subclass [{0}] of [{1}], it failed [{2}]", subclass, sealed,
            String.valueOf(failure));
        failures.add(failure);
      }
    }
    if (madeNull)
      return null;
    throw refusal(sealed, permitted, failures);
  }

  /**
   * The failure that ASM is unusable, or could not open a class, is the cause, if there is one, so validation says
   * how to fix it; any other failure is suppressed.
   */
  private static ReflectionException refusal(final Class<?> sealed, final List<Class<?>> permitted,
                                             final List<RuntimeException> failures) {
    RuntimeException cause = failures.isEmpty() ? null : failures.get(0);
    for (final RuntimeException failure : failures)
      if (ASMException.findIn(failure) != null) {
        cause = failure;
        break;
      }
    final ReflectionException refusal = ReflectionException.getInstance(refusalMessage(sealed, permitted), cause);
    for (final RuntimeException failure : failures)
      if (failure != cause)
        refusal.addSuppressed(failure);
    return refusal;
  }

  private static String refusalMessage(final Class<?> sealed, final List<Class<?>> permitted) {
    final List<String> names = new ArrayList<String>();
    for (final Class<?> subclass : permitted)
      names.add(subclass.getName());
    final String why = permitted.isEmpty()
        ? "the JDK loaded none of its permitted subclasses"
        : "none of its permitted subclasses " + names + " could be made";
    return "OpenPojo cannot make a [" + sealed.getName() + "]: it is sealed, and " + why + ". Register a"
        + " RandomGenerator for [" + sealed.getName() + "] with RandomFactory.addRandomGenerator(..).";
  }
}
