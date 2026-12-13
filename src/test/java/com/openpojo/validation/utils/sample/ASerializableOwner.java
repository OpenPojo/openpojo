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

package com.openpojo.validation.utils.sample;

import java.io.Serializable;

/**
 * A serializable class whose no-argument constructor leaves a final field of abstract type null, so SerializableTester
 * also builds it through the constructor that takes that field.
 */
public class ASerializableOwner implements Serializable {
  private final AnAbstractPerson owner;

  public ASerializableOwner() {
    this.owner = null;
  }

  public ASerializableOwner(AnAbstractPerson owner) {
    this.owner = owner;
  }

  public AnAbstractPerson getOwner() {
    return owner;
  }
}
