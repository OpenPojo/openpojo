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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TimeZone;
import java.util.regex.Pattern;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;

public class JdkRandomGeneratorsTest {
  private static final List<RandomGenerator> GENERATORS = Arrays.<RandomGenerator>asList(
      BufferRandomGenerator.getInstance(), CharsetRandomGenerator.getInstance(), ClockRandomGenerator.getInstance(),
      CurrencyRandomGenerator.getInstance(), FileRandomGenerator.getInstance(), FormatRandomGenerator.getInstance(),
      InetAddressRandomGenerator.getInstance(), MathContextRandomGenerator.getInstance(),
      OptionalRandomGenerator.getInstance(), PatternRandomGenerator.getInstance(), StreamRandomGenerator.getInstance());

  @Test
  public void eachGeneratorIsASingletonWithOnePrivateConstructor() {
    for (final RandomGenerator generator : GENERATORS) {
      final List<PojoMethod> constructors = PojoClassFactory.getPojoClass(generator.getClass()).getPojoConstructors();
      assertThat(generator + " constructors", constructors.size(), is(1));
      assertThat(generator + " constructor is private", constructors.get(0).isPrivate(), is(true));
    }
  }

  @Test
  public void eachDeclaredTypeIsMadeOfThatType() {
    for (final RandomGenerator generator : GENERATORS)
      for (final Class<?> type : generator.getTypes())
        Affirm.affirmTrue(generator + " made no " + type.getName(), type.isInstance(generator.doGenerate(type)));
  }

  @Test
  public void theSameSeedMakesTheSameValue() {
    for (final RandomGenerator generator : GENERATORS)
      for (final Class<?> type : generator.getTypes()) {
        RandomSource.reseed("a " + type.getName());
        final String first = describe(generator.doGenerate(type));
        RandomSource.reseed("a " + type.getName());
        assertThat("seeded " + type.getName(), describe(generator.doGenerate(type)), is(first));
      }
  }

  @Test
  public void anOptionalHoldsAValue() {
    assertThat(((Optional<?>) OptionalRandomGenerator.getInstance().doGenerate(Optional.class)).isPresent(), is(true));
  }

  @Test
  public void aFileIsARelativePath() {
    final File file = (File) FileRandomGenerator.getInstance().doGenerate(File.class);
    assertThat(file + " is absolute", file.isAbsolute(), is(false));
    assertThat(file + " has a parent", file.getParent(), nullValue());
  }

  @Test
  public void twoFilesDiffer() {
    RandomSource.reseed("two files");
    final Object first = FileRandomGenerator.getInstance().doGenerate(File.class);
    assertThat(FileRandomGenerator.getInstance().doGenerate(File.class), not(first));
  }

  @Test
  public void twoByteBuffersDiffer() {
    RandomSource.reseed("two byte buffers");
    final Object first = BufferRandomGenerator.getInstance().doGenerate(ByteBuffer.class);
    assertThat(BufferRandomGenerator.getInstance().doGenerate(ByteBuffer.class), not(first));
  }

  @Test
  public void eachDateFormatHasItsOwnTimeZone() {
    final DateFormat first = (DateFormat) FormatRandomGenerator.getInstance().doGenerate(DateFormat.class);
    final DateFormat second = (DateFormat) FormatRandomGenerator.getInstance().doGenerate(DateFormat.class);
    first.getTimeZone().setRawOffset(3600000);
    assertThat(second.getTimeZone().getRawOffset(), is(0));
  }

  @Test
  public void aDateFormatUsesUtcWhateverTheDefaultZone() {
    final TimeZone defaultZone = TimeZone.getDefault();
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
      final DateFormat format = (DateFormat) FormatRandomGenerator.getInstance().doGenerate(DateFormat.class);
      assertThat(format.getTimeZone().getID(), is("UTC"));
    } finally {
      TimeZone.setDefault(defaultZone);
    }
  }

  @Test
  public void aNumberFormatUsesTheRootLocaleWhateverTheDefault() {
    final Locale defaultLocale = Locale.getDefault(Locale.Category.FORMAT);
    try {
      Locale.setDefault(Locale.Category.FORMAT, Locale.GERMANY);
      for (int attempt = 0; attempt < 20; attempt++) {
        final DecimalFormat format =
            (DecimalFormat) FormatRandomGenerator.getInstance().doGenerate(DecimalFormat.class);
        assertThat(format.getDecimalFormatSymbols().getDecimalSeparator(), is(Character.valueOf('.')));
      }
    } finally {
      Locale.setDefault(Locale.Category.FORMAT, defaultLocale);
    }
  }

  private static byte[] readAll(final ByteArrayInputStream stream) {
    final byte[] bytes = new byte[stream.available()];
    stream.read(bytes, 0, bytes.length);
    return bytes;
  }

  private static String readAll(final Reader reader) {
    final StringBuilder text = new StringBuilder();
    try {
      for (int next = reader.read(); next != -1; next = reader.read())
        text.append((char) next);
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
    return text.toString();
  }

  /**
   * Streams, readers and some other values compare by identity, so two draws are compared by their content instead.
   */
  private static String describe(final Object value) {
    if (value instanceof ByteArrayInputStream)
      return "stream of " + Arrays.toString(readAll((ByteArrayInputStream) value));
    if (value instanceof Reader)
      return "reader of " + readAll((Reader) value);
    if (value instanceof Buffer)
      return value + " holding " + value.hashCode();
    if (value instanceof Pattern)
      return ((Pattern) value).pattern();
    if (value instanceof ByteArrayOutputStream || value instanceof StringWriter)
      return value.getClass().getName();
    if (value instanceof DecimalFormat)
      return ((DecimalFormat) value).toPattern();
    if (value instanceof SimpleDateFormat)
      return ((SimpleDateFormat) value).toPattern();
    return String.valueOf(value);
  }
}
