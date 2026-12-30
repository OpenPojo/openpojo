/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

package com.openpojo.validation.enumbodies.sampleclasses;

/**
 * Each constant has a body, so the compiler makes a class for each, {@code Operation$1} and {@code Operation$2},
 * whose superclass is this enum.
 */
public enum Operation {
  ADD {
    int apply(int a, int b) {
      return a + b;
    }
  },
  SUBTRACT {
    int apply(int a, int b) {
      return a - b;
    }
  };

  abstract int apply(int a, int b);
}
