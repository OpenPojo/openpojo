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
 * equals compares name with ==; every instance gets its own lock, which equals ignores.
 */
public class ALockedComparingAStringWithDoubleEquals {
  private final Object lock = new Object();
  private String name;

  @Override
  public boolean equals(Object other) {
    return other instanceof ALockedComparingAStringWithDoubleEquals
        && name == ((ALockedComparingAStringWithDoubleEquals) other).name;
  }

  @Override
  public int hashCode() {
    synchronized (lock) {
      return name == null ? 0 : name.hashCode();
    }
  }
}
