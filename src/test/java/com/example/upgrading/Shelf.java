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
package com.example.upgrading;

import java.util.ArrayList;
import java.util.List;

/**
 * Its size() counts the items on the shelf, so it is not the getter of size, the number of items it holds.
 */
public class Shelf {
  private int size;
  private List<String> items = new ArrayList<String>();

  public void setSize(int size) {
    this.size = size;
  }

  public List<String> getItems() {
    return items;
  }

  public void setItems(List<String> items) {
    this.items = items;
  }

  public int size() {
    return items.size();
  }
}
