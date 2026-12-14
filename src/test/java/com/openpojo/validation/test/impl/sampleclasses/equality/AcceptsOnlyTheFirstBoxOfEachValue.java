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

import java.util.HashMap;
import java.util.Map;

/**
 * Its constructor accepts an id only in the first Long object it saw holding that value, until {@link #reset()}, so
 * an equal but separate Long is rejected.
 */
public final class AcceptsOnlyTheFirstBoxOfEachValue {
  private static final Map<Long, Long> FIRST_BOXES = new HashMap<Long, Long>();
  private final Long id;

  public AcceptsOnlyTheFirstBoxOfEachValue(Long id) {
    final Long first = FIRST_BOXES.get(id);
    if (first == null)
      FIRST_BOXES.put(id, id);
    else if (first != id)
      throw new IllegalArgumentException("not the first box");
    this.id = id;
  }

  public static void reset() {
    FIRST_BOXES.clear();
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AcceptsOnlyTheFirstBoxOfEachValue
        && id.equals(((AcceptsOnlyTheFirstBoxOfEachValue) other).id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
