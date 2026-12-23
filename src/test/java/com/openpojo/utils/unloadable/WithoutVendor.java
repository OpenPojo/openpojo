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

package com.openpojo.utils.unloadable;

import java.net.URL;
import java.net.URLClassLoader;

/**
 * Loads the classes of this package tree itself and finds none of its {@code vendor} package, as when a library the
 * classes were compiled against is missing at run time. A class that extends a vendor type then fails to load, and one
 * with a field of a vendor type loads but its fields cannot be read.
 */
public class WithoutVendor extends URLClassLoader {
  private static final String THIS_PACKAGE_TREE = WithoutVendor.class.getPackage().getName() + ".";
  private static final String VENDOR = THIS_PACKAGE_TREE + "vendor.";

  public WithoutVendor() {
    super(new URL[] { WithoutVendor.class.getProtectionDomain().getCodeSource().getLocation() },
        WithoutVendor.class.getClassLoader());
  }

  @Override
  protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
    if (name.startsWith(VENDOR))
      throw new ClassNotFoundException(name);
    if (!name.startsWith(THIS_PACKAGE_TREE))
      return super.loadClass(name, resolve);
    synchronized (getClassLoadingLock(name)) {
      Class<?> loaded = findLoadedClass(name);
      return loaded != null ? loaded : findClass(name);
    }
  }
}
