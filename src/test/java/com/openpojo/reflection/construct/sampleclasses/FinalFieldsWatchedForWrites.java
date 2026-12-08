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

package com.openpojo.reflection.construct.sampleclasses;

import java.io.Serializable;
import java.util.IdentityHashMap;
import java.util.Map;

import com.openpojo.business.annotation.BusinessKey;

/**
 * Remembers the value each instance was constructed with, so a test can tell whether anything wrote to the
 * final field afterwards.
 */
public class FinalFieldsWatchedForWrites implements Serializable {
  private static final long serialVersionUID = 1L;

  private static final Map<FinalFieldsWatchedForWrites, Object> CONSTRUCTED_WITH =
      new IdentityHashMap<FinalFieldsWatchedForWrites, Object>();

  @BusinessKey
  private final String name;

  @BusinessKey
  private final int code;

  public FinalFieldsWatchedForWrites() {
    this(null, 0);
  }

  public FinalFieldsWatchedForWrites(String name, int code) {
    this.name = name;
    this.code = code;
    synchronized (CONSTRUCTED_WITH) {
      CONSTRUCTED_WITH.put(this, name + "/" + code);
    }
  }

  public String getName() {
    return name;
  }

  public int getCode() {
    return code;
  }

  public static void reset() {
    synchronized (CONSTRUCTED_WITH) {
      CONSTRUCTED_WITH.clear();
    }
  }

  public static int instancesCreated() {
    synchronized (CONSTRUCTED_WITH) {
      return CONSTRUCTED_WITH.size();
    }
  }

  /** @return the number of instances whose final fields no longer hold what the constructor assigned. */
  public static int instancesWrittenAfterConstruction() {
    int written = 0;
    synchronized (CONSTRUCTED_WITH) {
      for (Map.Entry<FinalFieldsWatchedForWrites, Object> entry : CONSTRUCTED_WITH.entrySet()) {
        FinalFieldsWatchedForWrites instance = entry.getKey();
        if (!entry.getValue().equals(instance.name + "/" + instance.code))
          written++;
      }
    }
    return written;
  }
}
