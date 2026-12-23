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

import java.io.Serializable;

/**
 * Broken: serializable, with a final field of a type that is not. The no-argument constructor leaves the field null,
 * so SerializableTester meets it only through the constructor that takes the abstract type.
 */
public class ABrokenEnvelope implements Serializable {
  private static final long serialVersionUID = 1L;
  private final AnAbstractKind kind;

  public ABrokenEnvelope() {
    this.kind = null;
  }

  public ABrokenEnvelope(AnAbstractKind kind) {
    this.kind = kind;
  }

  public AnAbstractKind getKind() {
    return kind;
  }
}
