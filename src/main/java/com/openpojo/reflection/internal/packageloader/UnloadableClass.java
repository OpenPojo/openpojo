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

import java.lang.reflect.Type;

import com.openpojo.reflection.exception.ReflectionException;

/**
 * Stands among the types of a scanned package for a class that is there and cannot be loaded, as when its superclass
 * is missing at run time, so that the scan can go on and name it with the others at its end.
 * <br>
 * This class is internal to OpenPojo and may change.
 */
public final class UnloadableClass implements Type {
  private final String className;
  private final ReflectionException failure;

  UnloadableClass(final String className, final LinkageError cause) {
    this.className = className;
    this.failure = failureOf(className, cause);
  }

  /**
   * @param className
   *     The name of the class that cannot be loaded.
   * @param cause
   *     What loading it, or reading its fields, methods and constructors, ended in.
   * @return the failure that names the class and the cause, which names the missing type.
   */
  public static ReflectionException failureOf(final String className, final LinkageError cause) {
    return ReflectionException.getInstance("Class [" + className + "] cannot be loaded: " + cause, cause);
  }

  public String getClassName() {
    return className;
  }

  public ReflectionException getFailure() {
    return failure;
  }
}
