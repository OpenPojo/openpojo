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
 * Its constructor accepts a name only when it is the JVM's canonical copy, so an equal but separate String is rejected.
 */
public final class AcceptsOnlyCanonicalStrings {
  private final String name;

  public AcceptsOnlyCanonicalStrings(String name) {
    if (name.intern() != name)
      throw new IllegalArgumentException("not canonical");
    this.name = name;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AcceptsOnlyCanonicalStrings && name.equals(((AcceptsOnlyCanonicalStrings) other).name);
  }

  @Override
  public int hashCode() {
    return name.hashCode();
  }
}
