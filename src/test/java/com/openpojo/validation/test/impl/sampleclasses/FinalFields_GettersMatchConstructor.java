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

package com.openpojo.validation.test.impl.sampleclasses;

public class FinalFields_GettersMatchConstructor {
  private final String name;
  private final int count;
  private final String upperName;

  public FinalFields_GettersMatchConstructor() {
    this(null, 0);
  }

  public FinalFields_GettersMatchConstructor(String name, int count) {
    this.name = name;
    this.count = count;
    this.upperName = name == null ? null : name.toUpperCase();
  }

  public String getName() {
    return name;
  }

  public int getCount() {
    return count;
  }

  public String getUpperName() {
    return upperName;
  }
}
