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

/**
 * name() and name(String) are private helpers named after the field: no caller outside the class can use them, so
 * neither is its accessor.
 */
public class PrivateBareNameHelpers {
  private String name;

  public String describe() {
    return "Named " + name();
  }

  public void rename(String newName) {
    name(newName);
  }

  private String name() {
    return name == null ? "nobody" : name;
  }

  private void name(String name) {
    this.name = name.trim();
  }
}
