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

package com.openpojo.reflection.internal.bytecode.asm;

import java.lang.reflect.Modifier;

final class RuntimePackage {

  private RuntimePackage() {
    throw new UnsupportedOperationException(RuntimePackage.class.getName() + " should not be constructed!");
  }

  static String of(String className) {
    int lastDot = className.lastIndexOf('.');
    return lastDot < 0 ? "" : className.substring(0, lastDot);
  }

  /**
   * @param className a class's binary name.
   * @return true when only the JDK may define a class of that name: the JVM refuses every java.* name from any other
   * class loader.
   */
  static boolean isJdkOnly(String className) {
    return className.startsWith("java.");
  }

  static String of(Class<?> type) {
    return of(type.getName());
  }

  static boolean same(Class<?> one, Class<?> other) {
    return one.getClassLoader() == other.getClassLoader() && of(one).equals(of(other));
  }

  /**
   * @param modifiers a class or member's modifiers.
   * @return true when it is reachable only from its own runtime package.
   */
  static boolean isPackagePrivate(int modifiers) {
    return (modifiers & (Modifier.PUBLIC | Modifier.PROTECTED | Modifier.PRIVATE)) == 0;
  }

  /**
   * @param modifiers a class's modifiers, as Class.getModifiers() gives them.
   * @return true when its class file says it is public: it is declared public, or it is a protected nested class.
   */
  static boolean isPublicInItsClassFile(int modifiers) {
    return (modifiers & (Modifier.PUBLIC | Modifier.PROTECTED)) != 0;
  }
}
