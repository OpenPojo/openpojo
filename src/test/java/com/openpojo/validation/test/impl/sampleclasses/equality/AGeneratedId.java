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

import java.util.UUID;

/**
 * The constructor gives id a new value in every instance, and equals compares it.
 */
public class AGeneratedId {
  private final UUID id;
  private String name;

  public AGeneratedId() {
    this.id = UUID.randomUUID();
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof AGeneratedId))
      return false;
    AGeneratedId that = (AGeneratedId) other;
    return id.equals(that.id) && String.valueOf(name).equals(String.valueOf(that.name));
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
