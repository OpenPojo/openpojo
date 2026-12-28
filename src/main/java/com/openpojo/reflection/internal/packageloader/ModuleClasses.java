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

import java.io.Closeable;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Type;
import java.net.URI;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.runtime.Java;
import com.openpojo.reflection.internal.runtime.JavaRuntime;

/**
 * The classes of the modules the JVM started with, the JDK's own left out (Java 9+).
 * <p>
 * A class loader names one place for a package of a module. When a build patches a project's test folder into the
 * module of its main code, as Maven's Surefire does, that place is the test folder for every package the two share,
 * and for a module jar without entries for its folders there is no such place. So each module is asked for its
 * entries, which for a patched module are those of the module and of the patch.
 * <p>
 * The module API is called through reflection: OpenPojo is compiled for Java 8, which does not have it.
 *
 * @author oshoukry
 */
final class ModuleClasses {
  private static final String MODULE_LAYER = "java.lang.ModuleLayer";
  private static final String CONFIGURATION = "java.lang.module.Configuration";
  private static final String RESOLVED_MODULE = "java.lang.module.ResolvedModule";
  private static final String MODULE_REFERENCE = "java.lang.module.ModuleReference";
  private static final String MODULE_READER = "java.lang.module.ModuleReader";
  private static final String RUNTIME_IMAGE_SCHEME = "jrt";

  private static ModuleClasses bootLayerClasses;

  private final Set<String> classNames;

  private ModuleClasses(Set<String> classNames) {
    this.classNames = classNames;
  }

  /**
   * @return the classes of the modules this JVM started with, listed once; none on Java 8.
   * @throws ReflectionException
   *     when a module cannot be listed.
   */
  static synchronized ModuleClasses ofTheBootLayer() {
    if (bootLayerClasses == null)
      bootLayerClasses = JavaRuntime.featureVersion() < 9 ? new ModuleClasses(Collections.<String>emptySet())
          : in(call(MODULE_LAYER, "configuration", call(MODULE_LAYER, "boot", null)));
    return bootLayerClasses;
  }

  /**
   * @param configuration
   *     a java.lang.module.Configuration.
   * @return the classes of its modules, those of the runtime image left out: {@link RuntimeImage} lists them.
   * @throws ReflectionException
   *     when a module cannot be listed: finding no classes would let a validation pass without checking the ones in it.
   */
  static ModuleClasses in(Object configuration) {
    Set<String> classNames = new HashSet<String>();
    for (Object module : (Set<?>) call(CONFIGURATION, "modules", configuration)) {
      Object reference = call(RESOLVED_MODULE, "reference", module);
      if (isInTheRuntimeImage(reference))
        continue;
      try {
        addClassNames(reference, classNames);
      } catch (IOException | RuntimeException failure) {
        throw ReflectionException.getInstance("Failed to list the classes of module ["
            + call(RESOLVED_MODULE, "name", module) + "], " + failure.getMessage(), failure);
      }
    }
    return new ModuleClasses(classNames);
  }

  private static boolean isInTheRuntimeImage(Object reference) {
    Optional<?> location = (Optional<?>) call(MODULE_REFERENCE, "location", reference);
    return location.isPresent() && RUNTIME_IMAGE_SCHEME.equals(((URI) location.get()).getScheme());
  }

  private static void addClassNames(Object reference, Set<String> classNames) throws IOException {
    try (Closeable reader = (Closeable) call(MODULE_REFERENCE, "open", reference);
         Stream<?> entries = (Stream<?>) call(MODULE_READER, "list", reader)) {
      for (Iterator<?> each = entries.iterator(); each.hasNext(); ) {
        String entry = (String) each.next();
        if (Helper.isClass(entry))
          classNames.add(Helper.getFQClassName(entry));
      }
    }
  }

  /**
   * Calls a method that takes no parameters, on a type that Java 8 does not have.
   *
   * @throws ReflectionException
   *     when the method throws, or when this JVM does not have it.
   */
  static Object call(String type, String method, Object target) {
    try {
      return Class.forName(type).getMethod(method).invoke(target);
    } catch (InvocationTargetException thrown) {
      throw ReflectionException.getInstance(type + "." + method + "() threw " + thrown.getCause(), thrown.getCause());
    } catch (ReflectiveOperationException missing) {
      throw ReflectionException.getInstance(type + "." + method + "() cannot be called: " + missing, missing);
    }
  }

  boolean hasPackage(String packageName) {
    String prefix = packageName + Java.PACKAGE_DELIMITER;
    for (String className : classNames)
      if (className.startsWith(prefix))
        return true;
    return false;
  }

  Set<Type> getTypesInPackage(String packageName) {
    return Helper.loadClassesFromGivenPackage(classNames, packageName);
  }

  Set<String> getSubPackagesFor(String packageName) {
    return Helper.getSubPackagesOfPackage(classNames, packageName);
  }
}
