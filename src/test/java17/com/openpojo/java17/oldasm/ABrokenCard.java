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

package com.openpojo.java17.oldasm;

/**
 * Broken: equal cards have different hash codes, because hashCode() uses a field equals() ignores. Its final fields
 * are set only through the constructor that takes an abstract type, so a tester needs a generated subclass to vary
 * them.
 */
public class ABrokenCard {
  private final String name;
  private final AnAbstractKind kind;

  public ABrokenCard() {
    this.name = null;
    this.kind = null;
  }

  public ABrokenCard(String name, AnAbstractKind kind) {
    this.name = name;
    this.kind = kind;
  }

  public String getName() {
    return name;
  }

  public AnAbstractKind getKind() {
    return kind;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof ABrokenCard;
  }

  @Override
  public int hashCode() {
    return name == null ? 0 : name.hashCode();
  }
}
