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

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.Collection;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;

/**
 * Wraps a random array in a heap buffer of the asked type; a plain {@link Buffer} is a {@link ByteBuffer}.
 *
 * @author oshoukry
 */
public final class BufferRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { Buffer.class, ByteBuffer.class, CharBuffer.class,
      ShortBuffer.class, IntBuffer.class, LongBuffer.class, FloatBuffer.class, DoubleBuffer.class };
  private static final BufferRandomGenerator INSTANCE = new BufferRandomGenerator();

  public static BufferRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    if (type == CharBuffer.class)
      return CharBuffer.wrap(RandomFactory.getRandomValue(char[].class));
    if (type == ShortBuffer.class)
      return ShortBuffer.wrap(RandomFactory.getRandomValue(short[].class));
    if (type == IntBuffer.class)
      return IntBuffer.wrap(RandomFactory.getRandomValue(int[].class));
    if (type == LongBuffer.class)
      return LongBuffer.wrap(RandomFactory.getRandomValue(long[].class));
    if (type == FloatBuffer.class)
      return FloatBuffer.wrap(RandomFactory.getRandomValue(float[].class));
    if (type == DoubleBuffer.class)
      return DoubleBuffer.wrap(RandomFactory.getRandomValue(double[].class));
    return ByteBuffer.wrap(RandomFactory.getRandomValue(byte[].class));
  }

  private BufferRandomGenerator() {
  }
}
