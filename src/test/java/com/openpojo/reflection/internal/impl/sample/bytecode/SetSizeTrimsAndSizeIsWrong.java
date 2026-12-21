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

import java.util.ArrayList;
import java.util.List;

/**
 * setSize(int) trims the items and never writes the field size; size(int) writes it but stores another value.
 */
public class SetSizeTrimsAndSizeIsWrong {
  private final List<String> items = new ArrayList<String>();
  private int size;

  public int getSize() {
    return size;
  }

  public void setSize(int capacity) {
    while (items.size() > Math.max(capacity, 0))
      items.remove(items.size() - 1);
  }

  public void size(int size) {
    this.size = size + 1;
  }
}
