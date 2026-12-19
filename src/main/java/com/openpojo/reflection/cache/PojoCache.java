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

package com.openpojo.reflection.cache;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.openpojo.reflection.PojoClass;
import com.openpojo.registry.ScopedConfiguration;

/**
 * This is the Cache to hold references for PojoClasses, to prevent looking them up over and over.
 * <br>
 * An entry belongs to its class, not to the class's name: two class loaders that each load a class of the same name get
 * an entry each. It is kept while the class is reachable and never keeps the class's loader alive. A class has one
 * entry for the field prefixes registered with {@code AttributeHelper} and one for each set of prefixes a validator
 * is built with; changing the registered prefixes clears them all.
 *
 * @author oshoukry
 */
public class PojoCache {
  private static volatile ClassValue<ConcurrentMap<List<String>, PojoClass>> pojoClasses = newCache();

  /**
   * Retrieve an implementation from Cache.
   *
   * @param clazz
   *     The class the PojoClass was built for.
   * @return the PojoClass cached for the class under the field prefixes of the validator running on this thread, or
   * under the registered ones alone when none is; null if none is cached.
   */
  public static PojoClass getPojoClass(final Class<?> clazz) {
    return pojoClasses.get(clazz).get(currentFieldPrefixes());
  }

  /**
   * Add a PojoClass definition to the Cache, for the field prefixes of the validator running on this thread, or the
   * registered ones alone when none is.
   *
   * @param clazz
   *     The class the PojoClass was built for.
   * @param pojoClass
   *     The entry to add to the cache; null is not cached. An entry already cached for the class and prefixes is kept,
   *     so threads that build the same PojoClass at once all get the first one from {@link #getPojoClass(Class)}.
   */
  public static void addPojoClass(final Class<?> clazz, final PojoClass pojoClass) {
    if (pojoClass != null)
      pojoClasses.get(clazz).putIfAbsent(currentFieldPrefixes(), pojoClass);
  }

  /**
   * This method will clear the cache, for every validator's field prefixes. Registering or unregistering a field
   * prefix calls it.
   * Note: Calling this under a heavy loads can have negatively impact performance.
   */
  public static void clear() {
    pojoClasses = newCache();
  }

  private static List<String> currentFieldPrefixes() {
    final ScopedConfiguration scope = ScopedConfiguration.current();
    return scope == null ? Collections.<String>emptyList() : scope.getFieldPrefixes();
  }

  private static ClassValue<ConcurrentMap<List<String>, PojoClass>> newCache() {
    return new ClassValue<ConcurrentMap<List<String>, PojoClass>>() {
      @Override
      protected ConcurrentMap<List<String>, PojoClass> computeValue(Class<?> type) {
        return new ConcurrentHashMap<List<String>, PojoClass>();
      }
    };
  }

  private PojoCache() {
    throw new UnsupportedOperationException(PojoCache.class.getName() + " should not be constructed!");
  }
}
