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

import java.util.ArrayList;
import java.util.List;

/**
 * size() counts the items, while the field size holds how many there were when last saved: size() never reads it.
 */
public class ItemsWithASizeField {
  private final List<String> items = new ArrayList<String>();
  private int size;

  public void add(String item) {
    items.add(item);
  }

  public int size() {
    return items.size();
  }

  public void save() {
    size = items.size();
  }

  public boolean isChanged() {
    return size != items.size();
  }
}
