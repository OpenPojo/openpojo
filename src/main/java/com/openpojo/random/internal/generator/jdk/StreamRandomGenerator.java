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

package com.openpojo.random.internal.generator.jdk;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.util.Arrays;
import java.util.Collection;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;

/**
 * Makes in-memory streams: an input stream or reader over random content, and an empty output stream or writer.
 *
 * @author oshoukry
 */
public final class StreamRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { InputStream.class, ByteArrayInputStream.class,
      OutputStream.class, ByteArrayOutputStream.class, Reader.class, StringReader.class, Writer.class,
      StringWriter.class };
  private static final StreamRandomGenerator INSTANCE = new StreamRandomGenerator();

  public static StreamRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    if (type == InputStream.class || type == ByteArrayInputStream.class)
      return new ByteArrayInputStream(RandomFactory.getRandomValue(byte[].class));
    if (type == OutputStream.class || type == ByteArrayOutputStream.class)
      return new ByteArrayOutputStream();
    if (type == Reader.class || type == StringReader.class)
      return new StringReader(RandomFactory.getRandomValue(String.class));
    return new StringWriter();
  }

  private StreamRandomGenerator() {
  }
}
