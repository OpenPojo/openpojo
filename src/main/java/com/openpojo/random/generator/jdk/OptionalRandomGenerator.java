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

package com.openpojo.random.generator.jdk;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.impl.ParameterizableFactory;

/**
 * Makes an {@link Optional}, {@link OptionalInt}, {@link OptionalLong} or {@link OptionalDouble} that holds a random
 * value, through their public factories: their constructors are private to java.base.
 *
 * @author oshoukry
 */
public final class OptionalRandomGenerator implements ParameterizableRandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { Optional.class, OptionalInt.class, OptionalLong.class,
      OptionalDouble.class };
  private static final OptionalRandomGenerator INSTANCE = new OptionalRandomGenerator();

  public static OptionalRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    if (type == OptionalInt.class)
      return OptionalInt.of(RandomFactory.getRandomValue(int.class));
    if (type == OptionalLong.class)
      return OptionalLong.of(RandomFactory.getRandomValue(long.class));
    if (type == OptionalDouble.class)
      return OptionalDouble.of(RandomFactory.getRandomValue(double.class));
    return Optional.of(RandomFactory.getRandomValue(String.class));
  }

  public Object doGenerate(final Parameterizable parameterizedType) {
    if (parameterizedType.getType() != Optional.class || parameterizedType.getParameterTypes().isEmpty())
      return doGenerate(parameterizedType.getType());
    final Type valueType = parameterizedType.getParameterTypes().get(0);
    return Optional.ofNullable(RandomFactory.getRandomValue(ParameterizableFactory.getInstance(valueType)));
  }

  private OptionalRandomGenerator() {
  }
}
