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

import java.io.File;
import java.util.Arrays;
import java.util.Collection;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

/**
 * Names a file by a random relative path, which need not exist, drawn from {@link RandomSource} so the seed repeats it.
 * <p>
 * A File is not built through one of its constructors: {@code File(String)}, the first of them, would make a path of
 * any random text, and {@code File(URI)} refuses any URI that is not a {@code file:} URI.
 *
 * @author oshoukry
 */
public final class FileRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { File.class };
  private static final String PREFIX = "openpojo-random-";
  private static final FileRandomGenerator INSTANCE = new FileRandomGenerator();

  public static FileRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    return new File(PREFIX + Long.toHexString(RandomSource.getRandom().nextLong()));
  }

  private FileRandomGenerator() {
  }
}
