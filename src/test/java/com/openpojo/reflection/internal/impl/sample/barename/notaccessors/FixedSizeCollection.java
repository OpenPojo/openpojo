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

package com.openpojo.reflection.internal.impl.sample.barename.notaccessors;

import java.util.AbstractCollection;
import java.util.Arrays;
import java.util.Iterator;

/**
 * size() is Collection's, even though it returns the field size: Collection gives it its meaning.
 */
public class FixedSizeCollection extends AbstractCollection<String> {
  private final String[] items = new String[0];
  private int size;

  public FixedSizeCollection() {
  }

  public FixedSizeCollection(int size) {
    this.size = size;
  }

  @Override
  public Iterator<String> iterator() {
    return Arrays.asList(items).iterator();
  }

  @Override
  public int size() {
    return size;
  }
}
