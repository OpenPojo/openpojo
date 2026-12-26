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

package com.openpojo.random.internal.util;

import java.lang.reflect.Type;
import java.util.Collection;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.exception.RandomGeneratorException;
import com.openpojo.random.internal.service.RandomGeneratorAdapter;
import com.openpojo.reflection.internal.impl.ParameterizableFactory;
import com.openpojo.registry.internal.ScopedConfiguration;

/**
 * @author oshoukry
 */
public class Helper {

  public static void assertIsAssignableTo(Class<?> type, Collection<Class<?>> knownTypes) {
    for (Class<?> knownType : knownTypes) {
      if (type.isAssignableFrom(knownType))
        return;
    }
    throw RandomGeneratorException.getInstance("Invalid type requested [" + type + "]");
  }

  /**
   * A type with no generator of its own, such as Comparable, is generated as one of the registered types assignable to
   * it, picked anew for each value. A sorted collection compares its elements, so they must all be of one type.
   *
   * @return the registered type to generate every value of the given type as, or the given type when it isn't generated
   * as another one.
   */
  public static Type settleOnRegisteredType(Type type) {
    Class<?> erasedType = ParameterizableFactory.getInstance(type).getType();
    RandomGenerator generator =
        ScopedConfiguration.currentRandomGeneratorService().getRandomGeneratorByType(erasedType);
    return generator instanceof RandomGeneratorAdapter ? ((RandomGeneratorAdapter) generator).getToType() : type;
  }

  private Helper() {
    throw new UnsupportedOperationException(Helper.class.getName() +  " should not be constructed!");
  }
}
