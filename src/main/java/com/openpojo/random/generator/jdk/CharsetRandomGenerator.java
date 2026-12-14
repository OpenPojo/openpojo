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

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

/**
 * Picks one of the JDK's available charsets, in name order so the seed repeats the pick.
 *
 * @author oshoukry
 */
public final class CharsetRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { Charset.class };
  private static final CharsetRandomGenerator INSTANCE = new CharsetRandomGenerator();
  private final List<Charset> charsets;

  public static CharsetRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    return charsets.get(RandomSource.getRandom().nextInt(charsets.size()));
  }

  private CharsetRandomGenerator() {
    charsets = Collections.unmodifiableList(new ArrayList<Charset>(Charset.availableCharsets().values()));
  }
}
