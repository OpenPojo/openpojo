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

package com.openpojo.reflection.internal.impl.sample.barename;

import java.util.concurrent.Callable;

/**
 * Accessors named after the field that reach it through anonymous classes, which the compiler puts in class files of
 * their own.
 */
public class BareNameAccessorsThroughAnonymousClasses {
  private String name;

  public String name() {
    return call(new Callable<String>() {
      public String call() {
        return name;
      }
    });
  }

  public BareNameAccessorsThroughAnonymousClasses name(final String name) {
    return call(new Callable<BareNameAccessorsThroughAnonymousClasses>() {
      public BareNameAccessorsThroughAnonymousClasses call() {
        BareNameAccessorsThroughAnonymousClasses.this.name = name;
        return BareNameAccessorsThroughAnonymousClasses.this;
      }
    });
  }

  private static <T> T call(Callable<T> callable) {
    try {
      return callable.call();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
