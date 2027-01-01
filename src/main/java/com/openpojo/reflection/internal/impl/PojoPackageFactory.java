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

package com.openpojo.reflection.internal.impl;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.PojoPackage;
import com.openpojo.reflection.internal.packageloader.UnloadableClasses;

/**
 * @author oshoukry
 */
public class PojoPackageFactory {

  /**
   * Orders the classes of a scan by name, so that the order does not depend on the JVM, its flags or the hash codes
   * of the classes found.
   */
  static final Comparator<PojoClass> BY_NAME = new Comparator<PojoClass>() {
    public int compare(final PojoClass first, final PojoClass second) {
      return first.getName().compareTo(second.getName());
    }
  };

  public static PojoPackage getPojoPackage(final String packageName) {
    return new PojoPackageImpl(packageName);
  }

  /**
   * @param packageName
   *     The package to read.
   * @param filter
   *     Filter to apply while enumerating, null for none.
   * @param unloadable
   *     Where each class found that cannot be loaded is noted, for the caller to warn of or to fail with.
   * @return the classes of the package that can be loaded and that the filter includes.
   */
  public static List<PojoClass> getPojoClasses(final String packageName, final PojoClassFilter filter,
                                               final UnloadableClasses unloadable) {
    return new PojoPackageImpl(packageName).getPojoClasses(filter, unloadable);
  }

  /**
   * @param packageName
   *     The package to start from.
   * @param filter
   *     Filter to apply while enumerating, null for none.
   * @param unloadable
   *     Where each class found that cannot be loaded is noted, for the caller to warn of or to fail with.
   * @return the classes of the package, and of every package under it, that can be loaded and that the filter includes.
   */
  public static List<PojoClass> getPojoClassesRecursively(final String packageName, final PojoClassFilter filter,
                                                          final UnloadableClasses unloadable) {
    final List<PojoClass> pojoClasses = new LinkedList<PojoClass>();

    final Queue<PojoPackageImpl> pending = new LinkedList<PojoPackageImpl>();
    pending.add(new PojoPackageImpl(packageName));

    while (!pending.isEmpty()) {
      final PojoPackageImpl entry = pending.remove();
      pending.addAll(entry.subPackages());
      pojoClasses.addAll(entry.getPojoClasses(filter, unloadable));
    }
    Collections.sort(pojoClasses, BY_NAME);
    return pojoClasses;
  }

  private PojoPackageFactory() {
    throw new UnsupportedOperationException(PojoPackageFactory.class.getName() + " should not be constructed!");
  }
}
