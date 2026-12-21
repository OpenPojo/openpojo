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

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.random.RandomFactory;

/**
 * A child of a parent class's loader, for a generated subclass that cannot be defined next to its parent. The OpenPojo
 * classes a generated subclass calls come from this OpenPojo, whether the parent's loader sees none or another copy.
 */
final class SubClassLoader extends ClassLoader {
  private static final Set<String> CALLED_BY_GENERATED_CODE = new HashSet<String>(Arrays.asList(
      RandomFactory.class.getName(), BusinessIdentity.class.getName()));

  SubClassLoader(ClassLoader parent) {
    super(parent);
  }

  Class<?> define(String className, byte[] byteCode) {
    return defineClass(className, byteCode, 0, byteCode.length);
  }

  @Override
  protected Class<?> loadClass(String className, boolean resolve) throws ClassNotFoundException {
    if (CALLED_BY_GENERATED_CODE.contains(className))
      return Class.forName(className, false, SubClassLoader.class.getClassLoader());
    return super.loadClass(className, resolve);
  }
}
