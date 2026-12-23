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

package com.openpojo.reflection.internal.packageloader;

import java.util.SortedMap;
import java.util.TreeMap;

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.exception.ReflectionException;

/**
 * The classes a package scan found and could not load. The scan notes each and goes on. At its end an enumeration
 * warns of each and returns the others, and a validation run fails once with all of them, in the order of their names.
 * <br>
 * This class is internal to OpenPojo and may change.
 */
public final class UnloadableClasses {
  private final SortedMap<String, ReflectionException> failures = new TreeMap<String, ReflectionException>();

  /**
   * @param className
   *     The name of the class that cannot be loaded. A class a scan finds twice, as one in a jar on the class path,
   *     is noted once, with the first failure.
   * @param failure
   *     Why, as {@link UnloadableClass#failureOf(String, LinkageError)} words it.
   */
  public void add(final String className, final ReflectionException failure) {
    if (!failures.containsKey(className))
      failures.put(className, failure);
  }

  /**
   * Logs a warning for each class noted.
   *
   * @param packageName
   *     The package the scan was asked for, which goes on without them.
   */
  public void warnOfEach(final String packageName) {
    for (ReflectionException failure : failures.values())
      LoggerFactory.getLogger(UnloadableClasses.class).warn("{0}, so the scan of package [{1}] goes on without it",
          failure.getMessage(), packageName);
  }

  /**
   * @param packageName
   *     The package the scan was asked for.
   * @throws ReflectionException
   *     naming every class noted, when there is one; its cause is the cause of the first.
   */
  public void failIfAny(final String packageName) {
    if (failures.isEmpty())
      return;
    final StringBuilder message = new StringBuilder("Package [" + packageName + "] has classes that cannot be loaded:");
    for (ReflectionException failure : failures.values())
      message.append("\n  ").append(failure.getMessage());
    throw ReflectionException.getInstance(message.toString(), failures.get(failures.firstKey()).getCause());
  }
}
