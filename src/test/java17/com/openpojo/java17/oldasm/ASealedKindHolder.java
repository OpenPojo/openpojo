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
 * A concrete class with a field of a sealed type: a tester needs a value of one of its permitted subclasses.
 */
public class ASealedKindHolder {
  private ASealedKind kind;

  public ASealedKind getKind() {
    return kind;
  }

  public void setKind(ASealedKind kind) {
    this.kind = kind;
  }
}
