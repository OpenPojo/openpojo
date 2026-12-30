/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

import java.util.Arrays;
import java.util.Collection;
import java.util.Random;
import java.util.UUID;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

/**
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class UUIDRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { UUID.class };
  private static final long VERSION_MASK = 0xF000L;
  private static final long VERSION_4 = 0x4000L;
  private static final long VARIANT_MASK = 0xC000000000000000L;
  private static final long VARIANT_2 = 0x8000000000000000L;

  private UUIDRandomGenerator() {

  }

  public static UUIDRandomGenerator getInstance() {
    return Instance.INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  /**
   * @return a version 4 UUID, like {@link UUID#randomUUID()}, drawn from {@link RandomSource} so the seed repeats it.
   */
  public Object doGenerate(Class<?> type) {
    final Random random = RandomSource.getRandom();
    final long mostSignificantBits = (random.nextLong() & ~VERSION_MASK) | VERSION_4;
    final long leastSignificantBits = (random.nextLong() & ~VARIANT_MASK) | VARIANT_2;
    return new UUID(mostSignificantBits, leastSignificantBits);
  }

  private static class Instance {
    private static final UUIDRandomGenerator INSTANCE = new UUIDRandomGenerator();
  }
}
