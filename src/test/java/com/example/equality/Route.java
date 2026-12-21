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

package com.example.equality;

// --8<-- [start:class]
public final class Route {
  private final String from;
  private final String to;
  private int cachedHash; // 0 until hashCode() is first called

  public Route(String from, String to) {
    this.from = from;
    this.to = to;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Route
        && from.equals(((Route) other).from)
        && to.equals(((Route) other).to);
  }

  @Override
  public int hashCode() {
    if (cachedHash == 0)
      cachedHash = 31 * from.hashCode() + to.hashCode();
    return cachedHash;
  }
}
// --8<-- [end:class]
