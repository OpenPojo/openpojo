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

/**
 * The class loader OpenPojo asks for a class or a resource when its caller names none, as for the classes of a
 * package it scans. Its own classes, and the logging and assertion libraries they are compiled against, are looked up
 * through the class loader that loaded OpenPojo instead.
 * <br>
 * This class is internal to OpenPojo and may change.
 */
public final class ContextClassLoader {

  private ContextClassLoader() {
    throw new UnsupportedOperationException(ContextClassLoader.class.getName() + " should not be constructed!");
  }

  /**
   * @return the context class loader of the current thread, or the class loader that loaded OpenPojo when the thread
   * has none.
   */
  public static ClassLoader get() {
    final ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
    return contextClassLoader != null ? contextClassLoader : ContextClassLoader.class.getClassLoader();
  }
}
