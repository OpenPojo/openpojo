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
 * The constructor clamps count to 0..3, so most different arguments give the same count.
 */
public final class AClampedCount {
  private final int count;

  public AClampedCount(int count) {
    this.count = Math.max(0, Math.min(count, 3));
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AClampedCount && count == ((AClampedCount) other).count;
  }

  @Override
  public int hashCode() {
    return count;
  }
}
