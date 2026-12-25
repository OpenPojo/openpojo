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

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;
import javax.xml.datatype.XMLGregorianCalendar;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.generator.AbstractGeneratorTest;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class XMLGregorianCalendarTest extends AbstractGeneratorTest {
  protected PojoClass getPojoClass() {
    return PojoClassFactory.getPojoClass(XMLGregorianCalendarRandomGenerator.class);
  }

  protected String getTypeName() {
    return XMLGregorianCalendar.class.getName();
  }

  protected RandomGenerator getRandomGenerator() {
    return XMLGregorianCalendarRandomGenerator.getInstance();
  }

  @Test
  public void shouldAlwaysGenerateValidXMLGregorianCalendarValuesAcrossFullRange() {
    RandomGenerator generator = getRandomGenerator();
    boolean sawNegativeYear = false;
    boolean sawPositiveYear = false;
    Set<Integer> years = new HashSet<Integer>();

    for (int i = 0; i < 50_000; i++) {
      XMLGregorianCalendar value = (XMLGregorianCalendar) generator.doGenerate(XMLGregorianCalendar.class);
      value.hashCode();
      Assert.assertTrue(value.equals(value.clone()));
      int year = value.getYear();
      if (year < 0) {
        sawNegativeYear = true;
      } else if (year > 0) {
        sawPositiveYear = true;
      }
      years.add(year);
    }

    Assert.assertTrue("Expected negative (BCE) years to be generated", sawNegativeYear);
    Assert.assertTrue("Expected positive (CE) years to be generated", sawPositiveYear);
    Assert.assertTrue("Expected diverse years to be generated", years.size() > 100);
  }

  @Test
  public void shouldMapYearZeroToNegativeOneAndClampLeapDay() {
    long juneEpoch = epochMillisInDefaultZone(OffsetDateTime.of(0, 6, 15, 10, 20, 30, 123_000_000, ZoneOffset.UTC));
    XMLGregorianCalendar mapped = XMLGregorianCalendarRandomGenerator.fromEpochMillis(juneEpoch);
    Assert.assertEquals(-1, mapped.getYear());
    Assert.assertEquals(6, mapped.getMonth());
    Assert.assertEquals(15, mapped.getDay());
    Assert.assertEquals(10, mapped.getHour());
    Assert.assertEquals(20, mapped.getMinute());
    Assert.assertEquals(30, mapped.getSecond());
    Assert.assertEquals(123, mapped.getMillisecond());
    Assert.assertEquals(TimeZone.getDefault().getOffset(juneEpoch) / 60_000, mapped.getTimezone());
    mapped.hashCode();
    Assert.assertTrue(mapped.equals(mapped.clone()));

    long leapDayYearZero = epochMillisInDefaultZone(OffsetDateTime.of(0, 2, 29, 12, 0, 0, 0, ZoneOffset.UTC));
    XMLGregorianCalendar clamped = XMLGregorianCalendarRandomGenerator.fromEpochMillis(leapDayYearZero);
    Assert.assertEquals(-1, clamped.getYear());
    Assert.assertEquals(2, clamped.getMonth());
    Assert.assertEquals(28, clamped.getDay());
    clamped.hashCode();
    Assert.assertTrue(clamped.equals(clamped.clone()));
  }

  @Test
  public void shouldClampOnlyTheLeapDayOfYearZero() {
    long februaryDay = epochMillisInDefaultZone(OffsetDateTime.of(0, 2, 15, 12, 0, 0, 0, ZoneOffset.UTC));
    XMLGregorianCalendar inFebruary = XMLGregorianCalendarRandomGenerator.fromEpochMillis(februaryDay);
    Assert.assertEquals(-1, inFebruary.getYear());
    Assert.assertEquals(2, inFebruary.getMonth());
    Assert.assertEquals(15, inFebruary.getDay());
    inFebruary.hashCode();
    Assert.assertTrue(inFebruary.equals(inFebruary.clone()));

    long twentyNinthOfMarch = epochMillisInDefaultZone(OffsetDateTime.of(0, 3, 29, 12, 0, 0, 0, ZoneOffset.UTC));
    XMLGregorianCalendar inMarch = XMLGregorianCalendarRandomGenerator.fromEpochMillis(twentyNinthOfMarch);
    Assert.assertEquals(-1, inMarch.getYear());
    Assert.assertEquals(3, inMarch.getMonth());
    Assert.assertEquals(29, inMarch.getDay());
    inMarch.hashCode();
    Assert.assertTrue(inMarch.equals(inMarch.clone()));
  }

  @Test
  public void shouldPreserveValidLeapDaysAndBoundaryEpochs() {
    long bceLeap = epochMillisInDefaultZone(OffsetDateTime.of(-4, 2, 29, 8, 15, 0, 0, ZoneOffset.UTC));
    XMLGregorianCalendar bceValue = XMLGregorianCalendarRandomGenerator.fromEpochMillis(bceLeap);
    Assert.assertEquals(-4, bceValue.getYear());
    Assert.assertEquals(2, bceValue.getMonth());
    Assert.assertEquals(29, bceValue.getDay());
    bceValue.hashCode();
    Assert.assertTrue(bceValue.equals(bceValue.clone()));

    long ceLeap = epochMillisInDefaultZone(OffsetDateTime.of(2024, 2, 29, 8, 15, 0, 0, ZoneOffset.UTC));
    XMLGregorianCalendar ceValue = XMLGregorianCalendarRandomGenerator.fromEpochMillis(ceLeap);
    Assert.assertEquals(2024, ceValue.getYear());
    Assert.assertEquals(2, ceValue.getMonth());
    Assert.assertEquals(29, ceValue.getDay());
    ceValue.hashCode();
    Assert.assertTrue(ceValue.equals(ceValue.clone()));

    for (long epoch : new long[] { 0L, Long.MIN_VALUE, Long.MAX_VALUE }) {
      XMLGregorianCalendar value = XMLGregorianCalendarRandomGenerator.fromEpochMillis(epoch);
      value.hashCode();
      Assert.assertTrue(value.equals(value.clone()));
    }
  }

  @Test
  public void shouldHandleNonUtcTimeZoneIncludingAsiaManila() {
    TimeZone previous = TimeZone.getDefault();
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Manila"));
    try {
      XMLGregorianCalendar epoch = XMLGregorianCalendarRandomGenerator.fromEpochMillis(0L);
      Assert.assertEquals(480, epoch.getTimezone());
      Assert.assertEquals(1970, epoch.getYear());
      Assert.assertEquals(1, epoch.getMonth());
      Assert.assertEquals(1, epoch.getDay());
      Assert.assertEquals(8, epoch.getHour());
      Assert.assertEquals(0, epoch.getMinute());
      Assert.assertEquals(0, epoch.getSecond());
      Assert.assertEquals(0, epoch.getMillisecond());
      epoch.hashCode();
      Assert.assertTrue(epoch.equals(epoch.clone()));

      for (long oldEpoch : new long[] { Long.MIN_VALUE, -50_000_000_000_000L }) {
        XMLGregorianCalendar oldValue = XMLGregorianCalendarRandomGenerator.fromEpochMillis(oldEpoch);
        Assert.assertEquals(480, oldValue.getTimezone());
        oldValue.hashCode();
        Assert.assertTrue(oldValue.equals(oldValue.clone()));
      }

      RandomGenerator generator = getRandomGenerator();
      for (int i = 0; i < 10_000; i++) {
        XMLGregorianCalendar value = (XMLGregorianCalendar) generator.doGenerate(XMLGregorianCalendar.class);
        value.hashCode();
        Assert.assertTrue(value.equals(value.clone()));
      }
    } finally {
      TimeZone.setDefault(previous);
    }
  }

  /**
   * The epoch at which the default time zone reads the given local date and time, by the offset the generator uses:
   * {@link TimeZone#getOffset(long)}, not the local mean time java.time's zones use for old dates.
   */
  private static long epochMillisInDefaultZone(OffsetDateTime localAsUtc) {
    int offsetMinutes = TimeZone.getDefault().getOffset(localAsUtc.toInstant().toEpochMilli()) / 60_000;
    return localAsUtc.withOffsetSameLocal(ZoneOffset.ofTotalSeconds(offsetMinutes * 60)).toInstant().toEpochMilli();
  }
}
