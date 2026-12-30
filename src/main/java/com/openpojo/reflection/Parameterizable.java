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

package com.openpojo.reflection;

import java.lang.reflect.Type;
import java.util.List;

/**
 * @author oshoukry
 */
public interface Parameterizable {
  /**
   * Return the type encapsulated.
   *
   * @return The type of the Parameterizable Object.
   */
  Class<?> getType();

  /**
   * @return True if Parameterized (i.e. List&lt;SomeClass&gt;).
   */
  boolean isParameterized();

  /**
   * Get the type arguments: SomeClass for a List&lt;SomeClass&gt;, [String, Integer] for a Map&lt;String,
   * Integer&gt;. Not parameterized: a field gives an empty list, or its component type when it is an array; a
   * constructor or method parameter gives its own type, Object for an unbounded type variable, and throws
   * UnsupportedOperationException for an array of a generic type such as T[]. Ask {@link #isParameterized()} first.
   *
   * @return the type arguments, or what a type that is not parameterized gives, as above.
   */
  List<Type> getParameterTypes();
}