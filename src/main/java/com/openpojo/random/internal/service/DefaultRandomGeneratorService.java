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

package com.openpojo.random.internal.service;

import java.util.*;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.reflection.Parameterizable;

/**
 * Safe to read on one thread while another registers a generator: a registration copies the two maps, adds the
 * generator's types to the copies and puts the copies in place, so a lookup reads maps that never change. The map of
 * parameterizable generators is put in place first, so such a generator found among the generators is found there
 * too.
 *
 * @author oshoukry
 */
public class DefaultRandomGeneratorService implements RandomGeneratorService {
  private volatile Map<Class<?>, RandomGenerator> concreteRandomGenerator = new HashMap<Class<?>, RandomGenerator>();
  private volatile Map<Class<?>, ParameterizableRandomGenerator> concreteParameterizableRandomGenerators =
      new HashMap<Class<?>, ParameterizableRandomGenerator>();
  private volatile RandomGenerator defaultRandomGenerator;
  private static final Comparator<Class<?>> BY_NAME = new Comparator<Class<?>>() {
    public int compare(Class<?> first, Class<?> second) {
      return first.getName().compareTo(second.getName());
    }
  };

  public String getName() {
    return this.getClass().getName();
  }

  public void registerRandomGenerator(final RandomGenerator randomGenerator) {
    final Collection<Class<?>> types = randomGenerator.getTypes();
    synchronized (this) {
      final Map<Class<?>, RandomGenerator> generators =
          new HashMap<Class<?>, RandomGenerator>(concreteRandomGenerator);
      final Map<Class<?>, ParameterizableRandomGenerator> parameterizableGenerators =
          new HashMap<Class<?>, ParameterizableRandomGenerator>(concreteParameterizableRandomGenerators);
      for (final Class<?> type : types) {
        generators.put(type, randomGenerator);
        if (randomGenerator instanceof ParameterizableRandomGenerator)
          parameterizableGenerators.put(type, (ParameterizableRandomGenerator) randomGenerator);
      }
      concreteParameterizableRandomGenerators = parameterizableGenerators;
      concreteRandomGenerator = generators;
    }
  }

  public void setDefaultRandomGenerator(final RandomGenerator randomGenerator) {
    defaultRandomGenerator = randomGenerator;
  }

  public RandomGenerator getDefaultRandomGenerator() {
    return defaultRandomGenerator;
  }

  public RandomGenerator getRandomGeneratorByType(final Class<?> type) {
    return getAppropriateRandomGenerator(type, concreteRandomGenerator);
  }

  public RandomGenerator getRandomGeneratorByParameterizable(Parameterizable type) {
    if (!type.isParameterized())
      return getAppropriateRandomGenerator(type.getType(), concreteRandomGenerator);

    return getAppropriateRandomGenerator(type.getType(), concreteParameterizableRandomGenerators);
  }

  @SuppressWarnings("unchecked")
  private RandomGenerator getAppropriateRandomGenerator(Class<?> type, Map randomGenerators) {
    RandomGenerator appropriateRandomGenerator = (RandomGenerator) randomGenerators.get(type);
    if (appropriateRandomGenerator == null) {
      final List assignableTypes = getAssignableTypesForType(type, randomGenerators.keySet());
      if (assignableTypes.size() == 0) {
        appropriateRandomGenerator = getDefaultRandomGenerator();
      } else {
        final int pick = RandomSource.getRandom().nextInt(assignableTypes.size());
        final Class<?> adaptToType = (Class<?>) assignableTypes.get(pick);
        appropriateRandomGenerator = new RandomGeneratorAdapter(type, adaptToType, (RandomGenerator) randomGenerators.get
            (adaptToType));
      }
    }
    return appropriateRandomGenerator;
  }

  public Collection<Class<?>> getRegisteredTypes() {
    return Collections.unmodifiableSet(concreteRandomGenerator.keySet());
  }

  /**
   * @return the registered types assignable to type, by name, so the seeded pick among them does not depend on the
   * iteration order of the registry.
   */
  private List<Class<?>> getAssignableTypesForType(final Class<?> type, final Set<Class<?>> registeredTypes) {
    final List<Class<?>> assignableTypes = new ArrayList<Class<?>>();
    for (final Class<?> registeredType : registeredTypes) {
      if (type.isAssignableFrom(registeredType)) {
        assignableTypes.add(registeredType);
      }
    }
    Collections.sort(assignableTypes, BY_NAME);
    return assignableTypes;
  }

}
