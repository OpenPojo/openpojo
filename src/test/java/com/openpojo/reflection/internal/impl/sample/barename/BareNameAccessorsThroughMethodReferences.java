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

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Accessors named after the field that reach it through method references to a nested class.
 */
public class BareNameAccessorsThroughMethodReferences {
  private String name;

  public String name() {
    return apply(Names::of);
  }

  public BareNameAccessorsThroughMethodReferences name(String name) {
    return store(Names::store, name);
  }

  private String apply(Function<BareNameAccessorsThroughMethodReferences, String> reader) {
    return reader.apply(this);
  }

  private BareNameAccessorsThroughMethodReferences store(
      BiFunction<BareNameAccessorsThroughMethodReferences, String, BareNameAccessorsThroughMethodReferences> writer,
      String name) {
    return writer.apply(this, name);
  }

  private static final class Names {
    static String of(BareNameAccessorsThroughMethodReferences accessors) {
      return accessors.name;
    }

    static BareNameAccessorsThroughMethodReferences store(BareNameAccessorsThroughMethodReferences accessors,
                                                         String name) {
      accessors.name = name;
      return accessors;
    }
  }
}
