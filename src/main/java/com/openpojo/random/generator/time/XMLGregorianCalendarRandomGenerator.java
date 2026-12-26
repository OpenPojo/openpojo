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

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collection;
import java.util.TimeZone;
import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.exception.RandomGeneratorException;

/**
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class XMLGregorianCalendarRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { XMLGregorianCalendar.class };
  private static final XMLGregorianCalendarRandomGenerator INSTANCE = new XMLGregorianCalendarRandomGenerator();

  private XMLGregorianCalendarRandomGenerator() {}

  public static RandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    return fromEpochMillis(RandomFactory.getRandomValue(Long.class));
  }

  static XMLGregorianCalendar fromEpochMillis(final long epochMillis) {
    int offsetMinutes = TimeZone.getDefault().getOffset(epochMillis) / 60_000;
    OffsetDateTime dateTime = Instant.ofEpochMilli(epochMillis).atOffset(ZoneOffset.ofTotalSeconds(offsetMinutes * 60));
    int year = dateTime.getYear();
    int month = dateTime.getMonthValue();
    int day = dateTime.getDayOfMonth();
    // XML Schema 1.0 forbids year 0; map it to -1 and clamp 29 Feb (year 0 is leap in ISO-8601, -1 is not in Xerces).
    if (year == 0) {
      year = -1;
      if (month == 2 && day == 29) {
        day = 28;
      }
    }

    try {
      return DatatypeFactory.newInstance().newXMLGregorianCalendar(
          year,
          month,
          day,
          dateTime.getHour(),
          dateTime.getMinute(),
          dateTime.getSecond(),
          dateTime.getNano() / 1_000_000,
          offsetMinutes);
    } catch (DatatypeConfigurationException e) {
      throw RandomGeneratorException.getInstance(e.getMessage(), e);
    }
  }

}
