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

package com.openpojo.utils.modulepath.shop.model;

/**
 * A class with two defects a validator finds when it can reach the fields: {@code setNote} stores nothing, and
 * {@code hashCode} uses a field {@code equals} ignores.
 */
public class Item {
  private String name;
  private String note;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getNote() {
    return note;
  }

  public void setNote(String note) {
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Item && (name == null ? ((Item) other).name == null : name.equals(((Item) other).name));
  }

  @Override
  public int hashCode() {
    return (name == null ? 0 : name.hashCode()) * 31 + (note == null ? 0 : note.hashCode());
  }
}
