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

package com.openpojo.validation.test.impl.sampleclasses.equality;

/**
 * Caches a hash code that differs between equal instances.
 */
public class ABrokenCachedHashCode {
  private String name;
  private int hash;

  @Override
  public boolean equals(Object other) {
    return other instanceof ABrokenCachedHashCode
        && String.valueOf(name).equals(String.valueOf(((ABrokenCachedHashCode) other).name));
  }

  @Override
  public int hashCode() {
    if (hash == 0)
      hash = System.identityHashCode(this);
    return hash;
  }
}
