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

package com.openpojo.reflection.construct.sampleclasses;

/**
 * A node of a tree: every constructor takes the parent, which may be null. Records which constructor made it.
 */
public class AClassWhoseConstructorsAllTakeItsOwnClass {
  private final String madeBy;
  private final AClassWhoseConstructorsAllTakeItsOwnClass parent;
  private final String data;

  public AClassWhoseConstructorsAllTakeItsOwnClass(final AClassWhoseConstructorsAllTakeItsOwnClass parent,
                                                   final String data) {
    this.madeBy = "(itself, String)";
    this.parent = parent;
    this.data = data;
  }

  public AClassWhoseConstructorsAllTakeItsOwnClass(final AClassWhoseConstructorsAllTakeItsOwnClass parent) {
    this.madeBy = "(itself)";
    this.parent = parent;
    this.data = null;
  }

  public String getMadeBy() {
    return madeBy;
  }

  public AClassWhoseConstructorsAllTakeItsOwnClass getParent() {
    return parent;
  }

  public String getData() {
    return data;
  }
}
