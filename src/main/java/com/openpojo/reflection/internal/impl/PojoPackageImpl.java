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

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;

import com.openpojo.log.internal.MessageFormatter;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.PojoPackage;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.packageloader.Package;
import com.openpojo.reflection.internal.packageloader.UnloadableClass;
import com.openpojo.reflection.internal.packageloader.UnloadableClasses;
import com.openpojo.reflection.internal.runtime.ClassUtil;
import com.openpojo.reflection.internal.runtime.Java;

/**
 * This class represents the abstraction of a JAVA Package as PojoPackageImpl.
 *
 * @author oshoukry
 */
class PojoPackageImpl implements PojoPackage {

  private final String packageName;
  private final PojoClass packageInfoPojoClass;
  private final Package jdkPackage;

  public String getName() {
    return packageName;
  }

  PojoPackageImpl(final String packageName) {
    if (packageName == null) {
      throw new IllegalArgumentException("PackageName can not be null");
    }

    this.packageName = packageName;

    jdkPackage = new Package(packageName);
    if (!jdkPackage.isValid()) {
      throw ReflectionException.getInstance(MessageFormatter.format("Package [{0}] is not valid", packageName));
    }

    Class<?> infoClass = ClassUtil.loadClass(packageName + Java.PACKAGE_DELIMITER + Java.PACKAGE_INFO);

    if (infoClass != null) {
      packageInfoPojoClass = PojoClassFactory.getPojoClass(infoClass);
    } else {
      packageInfoPojoClass = null;
    }
  }

  public List<PojoClass> getPojoClasses() {
    return getPojoClasses(null);
  }

  public List<PojoClass> getPojoClasses(final PojoClassFilter filter) {
    final UnloadableClasses unloadable = new UnloadableClasses();
    final List<PojoClass> pojoClasses = getPojoClasses(filter, unloadable);
    unloadable.warnOfEach(packageName);
    return pojoClasses;
  }

  /**
   * @param filter
   *     Filter to apply while enumerating, null for none.
   * @param unloadable
   *     Where a class of this package that cannot be loaded is noted, for the caller to warn of or to fail with.
   * @return the classes of this package that can be loaded and that the filter includes.
   */
  List<PojoClass> getPojoClasses(final PojoClassFilter filter, final UnloadableClasses unloadable) {
    List<PojoClass> pojoClasses = new LinkedList<PojoClass>();

    for (Type type : jdkPackage.getTypes()) {
      PojoClass pojoClass = pojoClassOf(type, unloadable);
      if (pojoClass != null && (filter == null || filter.include(pojoClass))) {
        pojoClasses.add(pojoClass);
      }
    }

    Collections.sort(pojoClasses, PojoPackageFactory.BY_NAME);
    return pojoClasses;
  }

  /**
   * @return the PojoClass of a type the scan found, or null for one that cannot be loaded, which is noted. A class
   * that has no PojoClass for another reason ends the scan with that failure.
   */
  private static PojoClass pojoClassOf(final Type type, final UnloadableClasses unloadable) {
    if (type instanceof UnloadableClass) {
      final UnloadableClass unloadableClass = (UnloadableClass) type;
      unloadable.add(unloadableClass.getClassName(), unloadableClass.getFailure());
      return null;
    }
    final Class<?> clazz = (Class<?>) type;
    try {
      return PojoClassFactory.getPojoClass(clazz);
    } catch (ReflectionException failure) {
      if (!(failure.getCause() instanceof LinkageError))
        throw failure;
      unloadable.add(clazz.getName(), failure);
      return null;
    }
  }

  public List<PojoPackage> getPojoSubPackages() {
    return new LinkedList<PojoPackage>(subPackages());
  }

  List<PojoPackageImpl> subPackages() {
    List<PojoPackageImpl> pojoPackages = new LinkedList<PojoPackageImpl>();
    for (Package entry : jdkPackage.getSubPackages()) {
      pojoPackages.add(new PojoPackageImpl(entry.getPackageName()));
    }
    Collections.sort(pojoPackages, new Comparator<PojoPackageImpl>() {
      public int compare(final PojoPackageImpl first, final PojoPackageImpl second) {
        return first.getName().compareTo(second.getName());
      }
    });
    return pojoPackages;
  }

  public <T extends Annotation> T getAnnotation(final Class<T> annotationClass) {
    if (packageInfoPojoClass == null) {
      return null;
    }
    return packageInfoPojoClass.getAnnotation(annotationClass);
  }

  public List<? extends Annotation> getAnnotations() {
    if (packageInfoPojoClass == null) {
      return Collections.emptyList();
    }
    return packageInfoPojoClass.getAnnotations();
  }

  @Override
  public String toString() {
    return String.format("PojoPackageImpl [packageName=%s]", packageName);
  }

}
