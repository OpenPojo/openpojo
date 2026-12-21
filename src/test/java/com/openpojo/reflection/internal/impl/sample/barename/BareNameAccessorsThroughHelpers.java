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
 * Accessors named after the field that reach it through a lambda or a private helper of the class.
 */
public class BareNameAccessorsThroughHelpers {
  private String name;
  private String label;

  public String name() {
    return read(() -> name);
  }

  public BareNameAccessorsThroughHelpers name(String name) {
    store(name);
    return this;
  }

  public String label() {
    return currentLabel();
  }

  public BareNameAccessorsThroughHelpers label(String label) {
    return read(() -> {
      this.label = label;
      return this;
    });
  }

  private static <T> T read(Callable<T> reader) {
    try {
      return reader.call();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private void store(String name) {
    this.name = name;
  }

  private String currentLabel() {
    return label;
  }
}
