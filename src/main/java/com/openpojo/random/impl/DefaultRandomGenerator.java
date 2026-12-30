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

package com.openpojo.random.impl;

import java.util.Collection;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.exception.BusinessException;
import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.exception.RandomGeneratorException;
import com.openpojo.random.internal.dynamic.ArrayRandomGenerator;
import com.openpojo.random.internal.dynamic.EnumRandomGenerator;
import com.openpojo.random.internal.dynamic.RandomInstanceFromInterfaceRandomGenerator;
import com.openpojo.random.internal.thread.GeneratedRandomValues;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.construct.PermittedSubclasses;
import com.openpojo.reflection.internal.runtime.JavaTypes;

/**
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class DefaultRandomGenerator implements RandomGenerator {
  private final RandomInstanceFromInterfaceRandomGenerator interfaceRandomGenerator =
      RandomInstanceFromInterfaceRandomGenerator.getInstance();
  private final EnumRandomGenerator enumRandomGenerator = EnumRandomGenerator.getInstance();
  private final ArrayRandomGenerator arrayRandomGenerator = ArrayRandomGenerator.getInstance();

  public Collection<Class<?>> getTypes() {
    throw RandomGeneratorException.getInstance("UnImplemented, this default RandomGenerator should be registered as " +
        "Default, and has " + "no explicit Types declared");
  }

  public Object doGenerate(final Class<?> type) {
    if (PermittedSubclasses.areNeededFor(type)) {
      return PermittedSubclasses.makeOne(type, new PermittedSubclasses.Maker() {
        public Object make(Class<?> permittedSubclass) {
          if (GeneratedRandomValues.contains(permittedSubclass))
            return null;
          return RandomFactory.getRandomValue(permittedSubclass);
        }
      });
    }

    final PojoClass typePojoClass = PojoClassFactory.getPojoClass(type);
    if (typePojoClass.isInterface()) {
      return interfaceRandomGenerator.doGenerate(type);
    }

    if (typePojoClass.isEnum()) {
      return enumRandomGenerator.doGenerate(type);
    }

    if (JavaTypes.isEnumConstantBody(type)) {
      for (final Object constant : type.getSuperclass().getEnumConstants())
        if (constant.getClass() == type)
          return constant;
    }

    if (typePojoClass.isArray()) {
      return arrayRandomGenerator.doGenerate(type);
    }

    LoggerFactory.getLogger(DefaultRandomGenerator.class).debug("Creating basic instance for type=[{0}] using " +
        "InstanceFactory", type);
    final Object instance = InstanceFactory.getLeastCompleteInstance(typePojoClass);
    if (missingFinalBusinessKey(typePojoClass, instance) == null)
      return instance;
    return mostCompleteInstance(typePojoClass);
  }

  /**
   * @return what BusinessIdentity says an instance with a final business key left null lacks, or null: when no such
   * key is null, and when BusinessIdentity takes the instance as it is, as with another key of its composite group.
   */
  private static String missingFinalBusinessKey(final PojoClass pojoClass, final Object instance) {
    return hasAFinalBusinessKeyLeftNull(pojoClass, instance) ? missingBusinessKey(instance) : null;
  }

  /**
   * A final field is never written, so a final business key the shortest constructor leaves null stays null. A key
   * that is not final is InstanceFactory's to fill, and an optional key may be null: neither is looked at here. Nor is
   * a key whose type is being made further up: RandomFactory gives null for it to end the cycle, to every constructor.
   */
  private static boolean hasAFinalBusinessKeyLeftNull(final PojoClass pojoClass, final Object instance) {
    for (final PojoField key : pojoClass.getPojoFieldsAnnotatedWith(BusinessKey.class))
      if (key.isFinal() && !isOptional(key.getAnnotation(BusinessKey.class)) && key.get(instance) == null
          && !GeneratedRandomValues.contains(key.getType()))
        return true;
    return false;
  }

  private static boolean isOptional(final BusinessKey key) {
    return !key.required() && !key.composite();
  }

  /**
   * @return what BusinessIdentity says the instance lacks, as a required key or every key of a composite group, or
   * null when it takes the instance as it is.
   */
  private static String missingBusinessKey(final Object instance) {
    try {
      IdentityFactory.getIdentityHandler(instance).validate(instance);
      return null;
    } catch (BusinessException missing) {
      return missing.getMessage();
    }
  }

  /**
   * The constructor with the most parameters, called with random values, is the other way OpenPojo tries to set a
   * final business key; no other constructor is tried. When it cannot be called with them, or leaves a final key
   * the instance needs null as well, OpenPojo cannot make a value that has its keys, and says how to make one.
   * Running out of memory for a size the constructor allocates by is one more way not to take random values; the
   * error is not kept as the cause, since an error among the causes of a failure stops a validator's whole run.
   */
  private static Object mostCompleteInstance(final PojoClass pojoClass) {
    final Object instance;
    try {
      instance = InstanceFactory.getMostCompleteInstance(pojoClass);
    } catch (RuntimeException refusal) {
      throw ReflectionException.getInstance(cannotSetMessage(pojoClass,
          "could not be called with random values, [" + refusal.getMessage() + "]"), refusal);
    } catch (OutOfMemoryError tooLarge) {
      throw ReflectionException.getInstance(cannotSetMessage(pojoClass,
          "could not be called with random values, [" + tooLarge + "]"));
    }
    final String missing = missingFinalBusinessKey(pojoClass, instance);
    if (missing != null)
      throw ReflectionException.getInstance(cannotSetMessage(pojoClass, "leaves it without one, [" + missing + "]"));
    return instance;
  }

  private static String cannotSetMessage(final PojoClass pojoClass, final String why) {
    return "OpenPojo cannot make a [" + pojoClass.getName() + "] with its business keys set: its constructor with the"
        + " most parameters " + why + ". Write a RandomGenerator that makes one and give it to the validator with"
        + " ValidatorBuilder.withRandomGenerator(..), or register it with RandomFactory.addRandomGenerator(..).";
  }
}
