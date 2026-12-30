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

package com.openpojo.random.generator.time;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.TimeZone;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

/**
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class TimeZoneRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPE = { TimeZone.class };
  private static final TimeZoneRandomGenerator INSTANCE = new TimeZoneRandomGenerator();
  private final ArrayList<String> availableZones;

  private TimeZoneRandomGenerator() {
    availableZones = new ArrayList<String>();
    String[] zones = TimeZone.getAvailableIDs();
    Arrays.sort(zones);
    availableZones.addAll(Arrays.asList(zones));
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPE);
  }

  public Object doGenerate(Class<?> type) {
    String anyZone = availableZones.get(RandomSource.getRandom().nextInt(availableZones.size()));
    return TimeZone.getTimeZone(anyZone);
  }

  public static TimeZoneRandomGenerator getInstance() {
    return INSTANCE;
  }

}
