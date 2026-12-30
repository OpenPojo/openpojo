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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.java.load.ClassUtil;

import static com.openpojo.random.internal.util.ReflectionHelper.getMethod;
import static com.openpojo.random.internal.util.ReflectionHelper.invokeMethod;

/**
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class ZoneIdRandomGenerator implements RandomGenerator {
  private static final String TYPE = "java.time.ZoneId";
  private static final ZoneIdRandomGenerator INSTANCE = new ZoneIdRandomGenerator();
  private final Class<?> zoneIdClass;

  public static ZoneIdRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    List<Class<?>> types = new ArrayList<Class<?>>();
    if (zoneIdClass != null)
      types.add(zoneIdClass);
    return types;
  }

  public Object doGenerate(Class<?> type) {
    Object[] availableZoneIds = getAvailableZones();
    return getZoneIdOf(availableZoneIds[RandomSource.getRandom().nextInt(availableZoneIds.length)].toString());
  }

  @SuppressWarnings("unchecked")
  private Object[] getAvailableZones() {
    Method getAvailableZoneIdsMethod = getMethod(zoneIdClass, "getAvailableZoneIds");
    Object[] zoneIds = ((Set<String>) invokeMethod(getAvailableZoneIdsMethod, null)).toArray();
    Arrays.sort(zoneIds);
    return zoneIds;
  }

  private Object getZoneIdOf(String availableZone) {
    Method ofMethod = getMethod(zoneIdClass, "of", String.class);
    return invokeMethod(ofMethod, null, availableZone);
  }

  private ZoneIdRandomGenerator() {
    zoneIdClass = ClassUtil.loadClass(TYPE);
  }
}
