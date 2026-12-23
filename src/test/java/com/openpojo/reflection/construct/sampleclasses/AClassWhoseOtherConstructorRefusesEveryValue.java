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
 * Its shortest constructor takes its own class and accepts null. Its other constructor refuses every value.
 */
public class AClassWhoseOtherConstructorRefusesEveryValue {
  private final AClassWhoseOtherConstructorRefusesEveryValue parent;

  public AClassWhoseOtherConstructorRefusesEveryValue(final AClassWhoseOtherConstructorRefusesEveryValue parent) {
    this.parent = parent;
  }

  public AClassWhoseOtherConstructorRefusesEveryValue(final String name, final int weight) {
    throw new IllegalArgumentException("refuses every value");
  }

  public AClassWhoseOtherConstructorRefusesEveryValue getParent() {
    return parent;
  }
}
