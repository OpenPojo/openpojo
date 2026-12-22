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

package com.openpojo.reflection.internal.runtime;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

import com.openpojo.reflection.internal.version.VersionParser;

/**
 * Facts about the running JVM.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class JavaRuntime {
  private static final int FEATURE_VERSION = parseFeatureVersion(System.getProperty("java.specification.version"));
  private static final ClassLoader PLATFORM_CLASS_LOADER = platformClassLoader();

  private JavaRuntime() {
    throw new UnsupportedOperationException(JavaRuntime.class.getName() + " should not be constructed!");
  }

  /**
   * @return the feature release of the running JVM: 8 for Java 8 ("1.8"), 21 for Java 21.
   */
  public static int featureVersion() {
    return FEATURE_VERSION;
  }

  /**
   * @param type a class.
   * @return true for a class of the JDK itself: one the boot class loader or the platform class loader (the extension
   * class loader on JDK 8) loaded. Its fields are its own business; from JDK 16 most cannot be read without --add-opens.
   */
  public static boolean isJdkClass(Class<?> type) {
    final ClassLoader loader = type.getClassLoader();
    return loader == null || loader == PLATFORM_CLASS_LOADER;
  }

  /**
   * @return the context class loader of the current thread, or the class loader that loaded OpenPojo when the thread
   * has none.
   */
  public static ClassLoader contextClassLoader() {
    final ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
    return contextClassLoader != null ? contextClassLoader : JavaRuntime.class.getClassLoader();
  }

  /**
   * @return ClassLoader.getPlatformClassLoader() from JDK 9, the extension class loader on JDK 8; null when a
   * SecurityManager denies looking either up, so that only the boot loader's classes are the JDK's.
   */
  private static ClassLoader platformClassLoader() {
    try {
      return (ClassLoader) ClassLoader.class.getMethod("getPlatformClassLoader").invoke(null);
    } catch (NoSuchMethodException onJava8) {
      return extensionClassLoaderOf(ClassLoader.getSystemClassLoader());
    } catch (IllegalAccessException e) {
      return extensionClassLoaderOf(ClassLoader.getSystemClassLoader());
    } catch (InvocationTargetException e) {
      return extensionClassLoaderOf(ClassLoader.getSystemClassLoader());
    } catch (SecurityException deniedGetClassLoader) {
      return null;
    }
  }

  /**
   * @param systemClassLoader the system class loader, which -Djava.system.class.loader may replace.
   * @return the ancestor just below the boot loader, or null when the system class loader has no parent: then only the
   * boot loader's classes are the JDK's.
   */
  static ClassLoader extensionClassLoaderOf(ClassLoader systemClassLoader) {
    ClassLoader loader = systemClassLoader;
    while (loader.getParent() != null)
      loader = loader.getParent();
    return loader == systemClassLoader ? null : loader;
  }

  static int parseFeatureVersion(String specificationVersion) {
    List<Integer> parts = VersionParser.getVersionParts(specificationVersion);
    if (parts.isEmpty())
      return 8;
    int first = parts.get(0);
    if (first == 1 && parts.size() > 1)
      return parts.get(1);
    return first;
  }
}
