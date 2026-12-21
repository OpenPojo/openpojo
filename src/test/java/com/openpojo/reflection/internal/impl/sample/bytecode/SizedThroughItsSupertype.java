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

package com.openpojo.reflection.internal.impl.sample.bytecode;

/**
 * getSize() reads the field through size(), which a helper calls on the instance as a Sized.
 */
public class SizedThroughItsSupertype extends Sized {
  private int size;

  @Override
  public int size() {
    return size;
  }

  public int getSize() {
    return sizeOf(this);
  }

  private static int sizeOf(Sized sized) {
    return sized.size();
  }
}
