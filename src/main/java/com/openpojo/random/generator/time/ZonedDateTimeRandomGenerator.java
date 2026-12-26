/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.random.generator.time;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.java.load.ClassUtil;

import static com.openpojo.random.internal.util.ReflectionHelper.getMethod;
import static com.openpojo.random.internal.util.ReflectionHelper.invokeMethod;

/**
 * This class generates random ZonedDateTime.
 * The random generation period is within +/- 100 years of the start of 2000 UTC, not of now, so the seed repeats it.
 *
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class ZonedDateTimeRandomGenerator implements RandomGenerator {

  private static final String TYPE = "java.time.ZonedDateTime";
  private static final ZonedDateTimeRandomGenerator INSTANCE = new ZonedDateTimeRandomGenerator();

  private static final String JAVA_TIME_INSTANT_CLASS = "java.time.Instant";
  private static final String JAVA_TIME_ZONEID_CLASS = "java.time.ZoneId";
  private final Class<?> zoneDateTimeClass;
  private final Class<?> javaTimeInstantClass;
  private final Class<?> javaTimeZoneIdClass;

  public static ZonedDateTimeRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    List<Class<?>> types = new ArrayList<Class<?>>();
    if (zoneDateTimeClass != null)
      types.add(zoneDateTimeClass);
    return types;
  }

  public Object doGenerate(Class<?> type) {
    final Random random = RandomSource.getRandom();
    long epochSecond = Duration.YEAR_2000_IN_EPOCH_SECONDS + random.nextLong() % Duration.ONE_HUNDRED_YEARS_IN_SECS;
    long nanoAdjustment = random.nextInt(Duration.NANOS_IN_A_SECOND);
    Method ofEpochSecond = getMethod(javaTimeInstantClass, "ofEpochSecond", long.class, long.class);
    Object instant = invokeMethod(ofEpochSecond, null, epochSecond, nanoAdjustment);

    Object randomZone = RandomFactory.getRandomValue(javaTimeZoneIdClass);
    Method ofInstant = getMethod(zoneDateTimeClass, "ofInstant", javaTimeInstantClass, javaTimeZoneIdClass);
    return invokeMethod(ofInstant, null, instant, randomZone);
  }

  private ZonedDateTimeRandomGenerator() {
    zoneDateTimeClass = ClassUtil.loadClass(TYPE);
    javaTimeInstantClass = ClassUtil.loadClass(JAVA_TIME_INSTANT_CLASS);
    javaTimeZoneIdClass = ClassUtil.loadClass(JAVA_TIME_ZONEID_CLASS);
  }

  private interface Duration {
    long SECONDS_IN_A_DAY = 60 * 60 * 24;
    long DAYS = 365;
    long YEARS = 100;
    long LEAP_YEARS = YEARS / 4;
    long TOTAL_DAYS = DAYS * YEARS + LEAP_YEARS;
    long ONE_HUNDRED_YEARS_IN_SECS = SECONDS_IN_A_DAY * TOTAL_DAYS;
    long YEAR_2000_IN_EPOCH_SECONDS = 946684800L;
    int NANOS_IN_A_SECOND = 1000000000;
  }
}
