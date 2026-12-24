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

import java.util.List;

/**
 * An abstract class whose constructor takes a generic parameter: the copy of it in the generated subclass gets a
 * generic signature, which ASM writes.
 */
public abstract class AnAbstractCrate {
  private final List<String> labels;

  public AnAbstractCrate(List<String> labels) {
    this.labels = labels;
  }

  public List<String> getLabels() {
    return labels;
  }

  public abstract double weight();
}
