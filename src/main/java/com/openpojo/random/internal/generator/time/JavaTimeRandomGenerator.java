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

package com.openpojo.random.internal.generator.time;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.random.exception.RandomGeneratorException;

/**
 * Random values for the java.time value types, built through their public factory methods.
 * <p>
 * Since JDK 16, java.base does not open java.time to reflection, so building these through their private
 * constructors fails (#149, #131).
 *
 * @author oshoukry
 */
public class JavaTimeRandomGenerator implements RandomGenerator {
  private static final JavaTimeRandomGenerator INSTANCE = new JavaTimeRandomGenerator();
  private static final List<Class<?>> TYPES = Collections.unmodifiableList(Arrays.<Class<?>>asList(
      Duration.class,
      LocalDate.class,
      LocalDateTime.class,
      LocalTime.class,
      MonthDay.class,
      OffsetDateTime.class,
      OffsetTime.class,
      Period.class,
      Year.class,
      YearMonth.class,
      ZoneOffset.class));

  private JavaTimeRandomGenerator() {
  }

  public static JavaTimeRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return TYPES;
  }

  public Object doGenerate(Class<?> type) {
    final Random random = RandomSource.getRandom();
    if (type == Duration.class)
      return Duration.ofSeconds(random.nextInt(), random.nextInt(1000000000));
    if (type == Period.class)
      return Period.of(random.nextInt(200) - 100, random.nextInt(24) - 12, random.nextInt(62) - 31);
    if (type == ZoneOffset.class)
      return ZoneOffset.ofTotalSeconds((random.nextInt(18 * 4 * 2 + 1) - 18 * 4) * 15 * 60);

    ZonedDateTime moment = (ZonedDateTime) RandomFactory.getRandomValue(ZonedDateTime.class);
    if (type == LocalDate.class)
      return moment.toLocalDate();
    if (type == LocalDateTime.class)
      return moment.toLocalDateTime();
    if (type == LocalTime.class)
      return moment.toLocalTime();
    if (type == MonthDay.class)
      return MonthDay.from(moment);
    if (type == OffsetDateTime.class)
      return moment.toOffsetDateTime();
    if (type == OffsetTime.class)
      return moment.toOffsetDateTime().toOffsetTime();
    if (type == Year.class)
      return Year.from(moment);
    if (type == YearMonth.class)
      return YearMonth.from(moment);
    throw RandomGeneratorException.getInstance("Unsupported type [" + type + "]");
  }
}
