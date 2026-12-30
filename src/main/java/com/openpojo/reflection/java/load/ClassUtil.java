/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

package com.openpojo.reflection.java.load;

/**
 * @author oshoukry
 * @deprecated OpenPojo's own class loading, not part of the API from 2.0. Load a class with the JDK:
 *     {@code Class.forName(name, true, Thread.currentThread().getContextClassLoader())} loads as
 *     {@code loadClass(name)} does, and throws for a class it cannot load where this returns null. Removed in 2.0.
 */
@Deprecated
public class ClassUtil {

  public static boolean isClassLoaded(String className) {
    return com.openpojo.reflection.internal.runtime.ClassUtil.isClassLoaded(className);
  }

  public static Class<?> loadClass(String className) {
    return com.openpojo.reflection.internal.runtime.ClassUtil.loadClass(className);
  }

  public static Class<?> loadClass(String className, boolean initialize) {
    return com.openpojo.reflection.internal.runtime.ClassUtil.loadClass(className, initialize);
  }

  public static Class<?> loadClass(String className, boolean initialize, ClassLoader classloader) {
    return com.openpojo.reflection.internal.runtime.ClassUtil.loadClass(className, initialize, classloader);
  }

  private ClassUtil() {
    throw new UnsupportedOperationException(ClassUtil.class.getName() +  " should not be constructed!");
  }
}
