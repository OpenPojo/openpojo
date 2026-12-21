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

package com.openpojo.reflection.internal.impl.sample.classes;

public class AClassThatThrows {
  public static final OutOfMemoryError FATAL = new OutOfMemoryError("pretend the heap ran out");

  public AClassThatThrows(String value) {
    throw new IllegalStateException("ctor boom");
  }

  public static void wrapsTheRoot() {
    throw new IllegalStateException("the wrapper", new IllegalArgumentException("the root"));
  }

  public static void takesAString(String value) {
  }

  public static void runsOutOfMemory() {
    throw FATAL;
  }

  public static void overflowsTheStack() {
    throw new StackOverflowError("too deep");
  }

  public static void throwsACycle() {
    IllegalStateException wrapper = new IllegalStateException("the wrapper");
    wrapper.initCause(new IllegalArgumentException("the root", wrapper));
    throw wrapper;
  }

  public static void wrapsWithoutAMessage() {
    throw new IllegalStateException(new IllegalArgumentException("the root"));
  }
}
