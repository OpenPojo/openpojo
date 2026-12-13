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
 * Each instance takes the next serial number, and equals holds only towards an instance made later: a.equals(b) but
 * not b.equals(a).
 */
public class AsymmetricEquals {
  private static int instances;
  private final int serial = instances++;
  private String name;

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof AsymmetricEquals))
      return false;
    AsymmetricEquals that = (AsymmetricEquals) other;
    return serial <= that.serial && String.valueOf(name).equals(String.valueOf(that.name));
  }

  @Override
  public int hashCode() {
    return String.valueOf(name).hashCode();
  }
}
