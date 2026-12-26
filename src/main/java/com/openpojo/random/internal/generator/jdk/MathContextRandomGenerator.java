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

import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collection;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

/**
 * Makes a math context with a random precision, up to that of {@link MathContext#DECIMAL128}, and rounding mode.
 *
 * @author oshoukry
 */
public final class MathContextRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { MathContext.class };
  private static final MathContextRandomGenerator INSTANCE = new MathContextRandomGenerator();

  public static MathContextRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    final int precision = RandomSource.getRandom().nextInt(MathContext.DECIMAL128.getPrecision() + 1);
    return new MathContext(precision, RandomFactory.getRandomValue(RoundingMode.class));
  }

  private MathContextRandomGenerator() {
  }
}
