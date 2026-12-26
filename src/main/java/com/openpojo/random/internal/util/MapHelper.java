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

package com.openpojo.random.internal.util;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.SortedMap;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.internal.impl.ParameterizableFactory;

/**
 * This Helper class populates the randomly generated map with some random elements.<br>
 * It is configured to generate anywhere between 1 - 5 elements in the map.
 *
 * @author oshoukry
 */
public class MapHelper {

  private static final int MAX_RANDOM_ELEMENTS = 5;

  @SuppressWarnings("unchecked")
  public static Map buildMap(Map map, Type key, Type value) {
    if (key == null || value == null || map == null)
      return map;

    int counter = RandomSource.getRandom().nextInt(MAX_RANDOM_ELEMENTS) + 1;
    Type keyType = map instanceof SortedMap ? Helper.settleOnRegisteredType(key) : key;
    map.clear();

    while (counter-- > 0) {
      Object nextKey = RandomFactory.getRandomValue(ParameterizableFactory.getInstance(keyType));
      Object nextValue = RandomFactory.getRandomValue(ParameterizableFactory.getInstance(value));
      map.put(nextKey, nextValue);
    }
    return map;
  }

  private MapHelper() {
    throw new UnsupportedOperationException(MapHelper.class.getName() + " should not be constructed!");
  }
}
