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

package com.openpojo.reflection.internal.service;

import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.filters.FilterChain;
import com.openpojo.reflection.internal.impl.PojoPackageFactory;
import com.openpojo.reflection.internal.packageloader.UnloadableClasses;
import com.openpojo.registry.ServiceRegistrar;

/**
 * The scan of a validation run over a package: the classes {@code PojoClassFactory} would enumerate, or a failure
 * that names every class of the package that cannot be loaded, where the enumeration warns of each and goes on. A run
 * that went on would pass without having checked them.
 * <br>
 * This class is internal to OpenPojo and may change.
 */
public final class StrictPackageScan {

  private StrictPackageScan() {
    throw new UnsupportedOperationException(StrictPackageScan.class.getName() + " should not be constructed!");
  }

  /**
   * @param packageName
   *     The package to read.
   * @param filters
   *     The filters to apply: a class is listed only when every one of them includes it.
   * @return the classes of the package that the filters include.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     naming every class of the package that cannot be loaded, once all of it is read.
   */
  public static List<PojoClass> of(final String packageName, final PojoClassFilter... filters) {
    final UnloadableClasses unloadable = new UnloadableClasses();
    final List<PojoClass> pojoClasses = PojoPackageFactory.getPojoClasses(packageName, chainOf(filters), unloadable);
    unloadable.failIfAny(packageName);
    return pojoClasses;
  }

  /**
   * @param packageName
   *     The package to start from.
   * @param filters
   *     The filters to apply: a class is listed only when every one of them includes it.
   * @return the classes of the package and of every package under it that the filters include.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     naming every class of those packages that cannot be loaded, once all of them are read.
   */
  public static List<PojoClass> recursively(final String packageName, final PojoClassFilter... filters) {
    final UnloadableClasses unloadable = new UnloadableClasses();
    final List<PojoClass> pojoClasses =
        PojoPackageFactory.getPojoClassesRecursively(packageName, chainOf(filters), unloadable);
    unloadable.failIfAny(packageName);
    return pojoClasses;
  }

  private static PojoClassFilter chainOf(final PojoClassFilter[] filters) {
    return new FilterChain(new FilterChain(filters), ServiceRegistrar.getInstance().getPojoCoverageFilterService());
  }
}
