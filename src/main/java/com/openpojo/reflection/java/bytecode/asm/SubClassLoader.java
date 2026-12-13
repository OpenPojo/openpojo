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

package com.openpojo.reflection.java.bytecode.asm;

final class SubClassLoader extends ClassLoader {
  private static final String OPENPOJO_PACKAGE_PREFIX = "com.openpojo.";

  SubClassLoader(ClassLoader parent) {
    super(parent);
  }

  Class<?> define(String className, byte[] byteCode) {
    return defineClass(className, byteCode, 0, byteCode.length);
  }

  @Override
  protected Class<?> findClass(String className) throws ClassNotFoundException {
    if (className.startsWith(OPENPOJO_PACKAGE_PREFIX))
      return Class.forName(className, false, SubClassLoader.class.getClassLoader());
    return super.findClass(className);
  }
}
