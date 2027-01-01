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

import java.util.Arrays;
import java.util.Collection;

import com.openpojo.random.RandomGenerator;

/**
 * This Random generator is for facilitative purpose only so no extra logic on any app needs to be set to handle void
 *
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class VoidRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { void.class, Void.class };

  private VoidRandomGenerator() {

  }

  public static RandomGenerator getInstance() {
    return Instance.INSTANCE;
  }

  public Object doGenerate(final Class<?> type) {
    return null;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  private static class Instance {
    private static final RandomGenerator INSTANCE = new VoidRandomGenerator();
  }
}
