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

package com.openpojo.java17.sample;

/**
 * hasReady() is not ready's accessor, ready() is; withCount(..) returns a copy with count changed, a wither.
 */
public record ARecordWithPrefixedMethods(boolean ready, int count) {
  public boolean hasReady() {
    return !ready;
  }

  public ARecordWithPrefixedMethods withCount(int count) {
    return new ARecordWithPrefixedMethods(ready, count);
  }
}
