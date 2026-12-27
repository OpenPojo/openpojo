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
import java.util.ArrayList;
import java.util.Collection;
import java.util.SortedMap;
import java.util.TreeMap;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.random.exception.RandomGeneratorException;
import com.openpojo.random.internal.service.RandomGeneratorAdapter;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.reflection.Parameterizable;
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
   * A sorted collection compares its elements, so they must all be of one type, and that type Comparable. An element
   * type that is generated as some other, registered type is settled here on one of them:
   * <ul>
   * <li>A type with no generator of its own, such as Comparable, is generated as one of the registered types assignable
   * to it, picked anew for each value. The pick is read from the {@link RandomGeneratorAdapter} the generator service
   * answers with, as OpenPojo's own services do. A service that generates such a type some other way gets the given
   * type back, and its values are still picked one by one.</li>
   * <li>A type that isn't Comparable, such as Object, Serializable or a type variable without a bound, is settled on
   * the generator service's pick too when that is Comparable, so that a validator's generators keep their precedence,
   * and otherwise on one of the registered types that are both of that type and Comparable.</li>
   * </ul>
   * A parameterized type that a {@link ParameterizableRandomGenerator} generates is left as given, so that the
   * generator still gets its type arguments; when several registered types can generate it, each value is still picked
   * among them.
   *
   * @return the registered type to generate every value of the given type as, or the given type when it isn't generated
   * as another one.
   */
  public static Type settleOnRegisteredType(Type type) {
    Parameterizable element = ParameterizableFactory.getInstance(type);
    RandomGeneratorService service = ScopedConfiguration.currentRandomGeneratorService();
    if (element.isParameterized()
        && service.getRandomGeneratorByParameterizable(element) instanceof ParameterizableRandomGenerator)
      return type;

    Class<?> erasedType = element.getType();
    RandomGenerator generator = service.getRandomGeneratorByType(erasedType);
    if (generator instanceof RandomGeneratorAdapter) {
      Class<?> picked = ((RandomGeneratorAdapter) generator).getToType();
      if (Comparable.class.isAssignableFrom(picked))
        return picked;
    }
    return Comparable.class.isAssignableFrom(erasedType) ? type : settleOnComparableType(type, erasedType, service);
  }

  /**
   * @return one of the registered types that are both of the erased type and Comparable, picked among them by name so
   * that a seed's pick does not depend on the order of the registry, or the given type when there is none.
   */
  private static Type settleOnComparableType(Type type, Class<?> erasedType, RandomGeneratorService service) {
    SortedMap<String, Class<?>> comparableTypes = new TreeMap<String, Class<?>>();
    for (Class<?> registeredType : service.getRegisteredTypes())
      if (erasedType.isAssignableFrom(registeredType) && Comparable.class.isAssignableFrom(registeredType))
        comparableTypes.put(registeredType.getName(), registeredType);

    if (comparableTypes.isEmpty())
      return type;
    int pick = RandomSource.getRandom().nextInt(comparableTypes.size());
    return new ArrayList<Class<?>>(comparableTypes.values()).get(pick);
  }

  private Helper() {
    throw new UnsupportedOperationException(Helper.class.getName() +  " should not be constructed!");
  }
}
