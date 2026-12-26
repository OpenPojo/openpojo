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

package com.openpojo.random.internal.generator.jdk;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collection;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;

/**
 * Makes a fixed clock at a random instant in a random zone.
 *
 * @author oshoukry
 */
public final class ClockRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { Clock.class };
  private static final ClockRandomGenerator INSTANCE = new ClockRandomGenerator();

  public static ClockRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    return Clock.fixed(RandomFactory.getRandomValue(Instant.class), RandomFactory.getRandomValue(ZoneId.class));
  }

  private ClockRandomGenerator() {
  }
}
