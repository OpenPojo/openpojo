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
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;

import com.openpojo.reflection.PojoClass;
import com.openpojo.registry.ScopedConfiguration;

/**
 * This is the Cache to hold references for PojoClasses, to prevent looking them up over and over.
 * <br>
 * An entry belongs to its class, not to the class's name: two class loaders that each load a class of the same name get
 * an entry each. It is kept while the class is reachable and never keeps the class's loader alive, nor, through a JDK
 * class, OpenPojo's own. A class has one entry for the field prefixes registered with {@code AttributeHelper} and one
 * for each set of prefixes a validator is built with; changing the registered prefixes clears them all.
 *
 * @author oshoukry
 */
public class PojoCache {
  private static final Set<ClassLoader> OPENPOJOS_LOADERS = loadersOf(PojoCache.class);
  private static volatile Entries entries = new Entries();

  /**
   * Retrieve an implementation from Cache.
   *
   * @param clazz
   *     The class the PojoClass was built for.
   * @return the PojoClass cached for the class under the field prefixes of the validator running on this thread, or
   * under the registered ones alone when none is; null if none is cached.
   */
  public static PojoClass getPojoClass(final Class<?> clazz) {
    return entries.of(clazz).get(currentFieldPrefixes());
  }

  /**
   * Retrieve an implementation from Cache, building and adding it when none is cached. The lookup, the build and the
   * add all use the cache as it was when the lookup began, so a PojoClass built while {@link #clear()} runs, perhaps
   * with the field prefixes it cleared for, is not kept.
   *
   * @param clazz
   *     The class to get the PojoClass of.
   * @param builder
   *     Builds the PojoClass of the class, under the field prefixes in effect; it may return null, which is not cached.
   * @return the PojoClass cached for the class under the current field prefixes, or the one the builder built.
   */
  public static PojoClass getPojoClass(final Class<?> clazz, final Function<Class<?>, PojoClass> builder) {
    final ConcurrentMap<List<String>, PojoClass> forClass = entries.of(clazz);
    final List<String> prefixes = currentFieldPrefixes();
    final PojoClass cached = forClass.get(prefixes);
    if (cached != null)
      return cached;
    final PojoClass built = builder.apply(clazz);
    if (built == null)
      return null;
    final PojoClass first = forClass.putIfAbsent(prefixes, built);
    return first != null ? first : built;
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
      entries.of(clazz).putIfAbsent(currentFieldPrefixes(), pojoClass);
  }

  /**
   * This method will clear the cache, for every validator's field prefixes. Registering or unregistering a field
   * prefix calls it.
   * Note: Calling this under a heavy loads can have negatively impact performance.
   */
  public static void clear() {
    entries = new Entries();
  }

  private static List<String> currentFieldPrefixes() {
    final ScopedConfiguration scope = ScopedConfiguration.current();
    return scope == null ? Collections.<String>emptyList() : scope.getFieldPrefixes();
  }

  /**
   * @return OpenPojo's class loader and its ancestors, the bootstrap loader as null.
   */
  private static Set<ClassLoader> loadersOf(final Class<?> type) {
    final Set<ClassLoader> loaders = Collections.newSetFromMap(new IdentityHashMap<ClassLoader, Boolean>());
    loaders.add(null);
    for (ClassLoader loader = type.getClassLoader(); loader != null; loader = parentOf(loader))
      loaders.add(loader);
    return loaders;
  }

  private static ClassLoader parentOf(final ClassLoader loader) {
    try {
      return loader.getParent();
    } catch (SecurityException denied) {
      return null;
    }
  }

  /**
   * A class that OpenPojo's loader or one of its ancestors loaded, such as a JDK class, lives at least as long as
   * OpenPojo, so its entries are kept in a map of OpenPojo's own. Any other class keeps its entries itself, through a
   * ClassValue, so they go when it does; a JDK class keeping them would keep OpenPojo's loader alive for good.
   */
  private static final class Entries {
    private final ConcurrentMap<Class<?>, ConcurrentMap<List<String>, PojoClass>> ofOpenPojosLoaders =
        new ConcurrentHashMap<Class<?>, ConcurrentMap<List<String>, PojoClass>>();
    private final ClassValue<ConcurrentMap<List<String>, PojoClass>> ofOtherLoaders =
        new ClassValue<ConcurrentMap<List<String>, PojoClass>>() {
          @Override
          protected ConcurrentMap<List<String>, PojoClass> computeValue(Class<?> type) {
            return new ConcurrentHashMap<List<String>, PojoClass>();
          }
        };

    ConcurrentMap<List<String>, PojoClass> of(final Class<?> clazz) {
      if (!OPENPOJOS_LOADERS.contains(clazz.getClassLoader()))
        return ofOtherLoaders.get(clazz);
      ConcurrentMap<List<String>, PojoClass> forClass = ofOpenPojosLoaders.get(clazz);
      if (forClass == null) {
        ofOpenPojosLoaders.putIfAbsent(clazz, new ConcurrentHashMap<List<String>, PojoClass>());
        forClass = ofOpenPojosLoaders.get(clazz);
      }
      return forClass;
    }
  }

  private PojoCache() {
    throw new UnsupportedOperationException(PojoCache.class.getName() + " should not be constructed!");
  }
}
