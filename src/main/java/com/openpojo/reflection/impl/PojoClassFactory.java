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

package com.openpojo.reflection.impl;

import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.filters.FilterChain;
import com.openpojo.registry.ServiceRegistrar;

/**
 * This is a factory class that builds a PojoClass representation given a class.
 *
 * @author oshoukry
 */
public final class PojoClassFactory {

  /**
   * Create a PojoClass for a given application Class.
   *
   * @param clazz
   *     Class to introspect.
   * @return A PojoClass meta representation for the clazz, never null.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when the fields, methods or constructors of the class cannot be read, as when one of them names a type that is
   *     missing at run time; it names the class and carries the {@link LinkageError}, which names the missing type.
   */
  public static PojoClass getPojoClass(final Class<?> clazz) {
    return ServiceRegistrar.getInstance().getPojoClassLookupService().getPojoClass(clazz);
  }

  /**
   * This method returns a list of PojoClasses in a package representation.
   *
   * @param packageName
   *     Package to introspect (eg. com.mypackage.pojo).
   * @return A list of PojoClasses: those of the package that can be loaded. A class that cannot, as when its
   *     superclass or the type of one of its fields is missing at run time, is left out, and a warning names it and the
   *     type it misses. A validation run over the package fails for such a class instead.
   */
  public static List<PojoClass> getPojoClasses(final String packageName) {
    return ServiceRegistrar.getInstance().getPojoClassLookupService().getPojoClasses(packageName);
  }

  /**
   * This method returns a list of PojoClasses in a package representation with filtering capabilities.
   *
   * @param packageName
   *     Package to introspect (eg. com.mypackage.pojo).
   * @param filters
   *     The filters to apply: a class is listed only when every one of them includes it. With none, or a null array,
   *     every class is listed; a null filter is skipped.
   * @return A list of PojoClasses: those that can be loaded and that the filters include. A class that cannot be loaded
   *     is left out with a warning, as {@link #getPojoClasses(String)} does, and no filter is asked about it.
   */
  public static List<PojoClass> getPojoClasses(final String packageName, final PojoClassFilter... filters) {
    return ServiceRegistrar.getInstance().getPojoClassLookupService().getPojoClasses(packageName,
        new FilterChain(filters));
  }

  /**
   * This method enumerates all classes in a package path. This method will enumerate using the class loader, so if
   * you're tests live in the same package as your code, make sure you pass in a filter that can weed those out for
   * testing.
   *
   * @param packageName
   *     The package name in question.
   * @param filters
   *     The filters to apply: a class is listed only when every one of them includes it. With none, or a null array,
   *     every class is listed; a null filter is skipped.
   * @return List of PojoClasses enumerated: those that can be loaded and that the filters include. A class that cannot
   *     be loaded is left out with a warning, as {@link #getPojoClasses(String)} does.
   */
  public static List<PojoClass> getPojoClassesRecursively(final String packageName, final PojoClassFilter... filters) {
    return ServiceRegistrar.getInstance().getPojoClassLookupService().getPojoClassesRecursively(packageName,
        new FilterChain(filters));
  }

  /**
   * Return a list of classes that implement/extend a given type
   *
   * @param packageName
   *     Parent package to recurse through.
   * @param type
   *     Inheritance type (can be interface / abstract class or class).
   * @param filters
   *     The filters to apply: a class is listed only when every one of them includes it. With none, or a null array,
   *     every class that extends type is listed; a null filter is skipped.
   * @return List of all Pojo's that extend type. A class that cannot be loaded is left out with a warning, as
   *     {@link #getPojoClasses(String)} does.
   */
  public static List<PojoClass> enumerateClassesByExtendingType(final String packageName, final Class<?> type,
                                                                final PojoClassFilter... filters) {
    return ServiceRegistrar.getInstance().getPojoClassLookupService().enumerateClassesByExtendingType(packageName, type,
        new FilterChain(filters));
  }

  private PojoClassFactory() {
    throw new UnsupportedOperationException(PojoClassFactory.class.getName() + " should not be constructed!");
  }
}
