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

import java.net.URL;
import java.net.URLClassLoader;

class ChildFirstClassLoader extends URLClassLoader {
  private final String packageName;

  ChildFirstClassLoader(Class<?> fromPackageOf) {
    super(new URL[] { fromPackageOf.getProtectionDomain().getCodeSource().getLocation() },
        ClassLoader.getSystemClassLoader());
    this.packageName = fromPackageOf.getPackage().getName();
  }

  @Override
  protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
    if (!name.startsWith(packageName + "."))
      return super.loadClass(name, resolve);
    synchronized (getClassLoadingLock(name)) {
      Class<?> loaded = findLoadedClass(name);
      if (loaded == null)
        loaded = findClass(name);
      if (resolve)
        resolveClass(loaded);
      return loaded;
    }
  }
}
