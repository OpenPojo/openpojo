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

import java.util.concurrent.atomic.AtomicLong;

/**
 * The constructor makes a new AtomicLong, whose equals() is identity, in every instance; equals compares its count.
 */
public class ACountFromAStart {
  private final AtomicLong count;

  public ACountFromAStart(long start) {
    this.count = new AtomicLong(start);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof ACountFromAStart && count.get() == ((ACountFromAStart) other).count.get();
  }

  @Override
  public int hashCode() {
    return (int) count.get();
  }
}
