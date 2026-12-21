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

package com.openpojo.random.sampleclasses;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Calendar;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.DelayQueue;
import javax.print.attribute.standard.JobStateReason;

import com.openpojo.random.internal.dynamic.sampleclasses.ASimpleInterface;
import com.openpojo.random.internal.util.SomeEnum;

@SuppressWarnings({ "unused", "rawtypes" })
public class AClassWithManyKindsOfFields {
  private boolean aBoolean;
  private int anInt;
  private Long aLong;
  private short aShort;
  private Byte aByte;
  private float aFloat;
  private double aDouble;
  private char aChar;
  private String aString;
  private BigDecimal aBigDecimal;
  private BigInteger aBigInteger;
  private Date aDate;
  private Calendar aCalendar;
  private Timestamp aTimestamp;
  private UUID aUuid;
  private SomeEnum anEnum;
  private String[] anArray;
  private int[] anIntArray;
  private List<String> aList;
  private Set<Integer> aSet;
  private Map<String, Long> aMap;
  private Map aRawMap;
  private TreeMap<String, Integer> aTreeMap;
  private EnumSet<SomeEnum> anEnumSet;
  private SortedSet aRawSortedSet;
  private DelayQueue aDelayQueue;
  private Instant anInstant;
  private LocalDateTime aLocalDateTime;
  private ZonedDateTime aZonedDateTime;
  private ZoneId aZoneId;
  private ZoneOffset aZoneOffset;
  private Duration aDuration;
  private Period aPeriod;
  private TimeZone aTimeZone;
  private JobStateReason aJobStateReason;
  private ASimpleInterface anInterface;
  private ASimpleInterface[] interfaces;
}
