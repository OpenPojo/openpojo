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

import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Format;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

/**
 * Makes a number, date or java.time formatter from a fixed list of patterns, in the root locale.
 *
 * @author oshoukry
 */
public final class FormatRandomGenerator implements RandomGenerator {
  private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
  private static final Class<?>[] TYPES = new Class<?>[] { Format.class, NumberFormat.class, DecimalFormat.class,
      DateFormat.class, SimpleDateFormat.class, DateTimeFormatter.class };
  private static final List<String> NUMBER_PATTERNS = Arrays.asList("0", "#,##0.###", "0.00", "0.###E0", "#%");
  private static final List<String> DATE_PATTERNS = Arrays.asList("yyyy-MM-dd", "yyyy-MM-dd'T'HH:mm:ss",
      "dd/MM/yyyy", "HH:mm", "EEE, d MMM yyyy HH:mm:ss Z");
  private static final List<DateTimeFormatter> DATE_TIME_FORMATTERS = Arrays.asList(DateTimeFormatter.BASIC_ISO_DATE,
      DateTimeFormatter.ISO_DATE, DateTimeFormatter.ISO_DATE_TIME, DateTimeFormatter.ISO_INSTANT,
      DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ISO_LOCAL_TIME, DateTimeFormatter.ISO_OFFSET_DATE_TIME,
      DateTimeFormatter.ISO_ZONED_DATE_TIME, DateTimeFormatter.RFC_1123_DATE_TIME);
  private static final FormatRandomGenerator INSTANCE = new FormatRandomGenerator();

  public static FormatRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    if (type == DateTimeFormatter.class)
      return pick(DATE_TIME_FORMATTERS);
    if (type == DateFormat.class || type == SimpleDateFormat.class) {
      final SimpleDateFormat format = new SimpleDateFormat(pick(DATE_PATTERNS), Locale.ROOT);
      format.setTimeZone(UTC);
      return format;
    }
    if (type == NumberFormat.class || type == DecimalFormat.class)
      return new DecimalFormat(pick(NUMBER_PATTERNS), DecimalFormatSymbols.getInstance(Locale.ROOT));
    return RandomSource.getRandom().nextBoolean() ? doGenerate(NumberFormat.class) : doGenerate(DateFormat.class);
  }

  private static <T> T pick(final List<T> choices) {
    return choices.get(RandomSource.getRandom().nextInt(choices.size()));
  }

  private FormatRandomGenerator() {
  }
}
