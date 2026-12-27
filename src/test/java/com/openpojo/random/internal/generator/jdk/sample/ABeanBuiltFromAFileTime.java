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

package com.openpojo.random.internal.generator.jdk.sample;

import java.nio.file.attribute.FileTime;

/**
 * A bean with no field of a JDK type OpenPojo cannot make, but whose only constructor takes one.
 */
public class ABeanBuiltFromAFileTime {
  private long modifiedMillis;

  public ABeanBuiltFromAFileTime(FileTime modified) {
    this.modifiedMillis = modified == null ? 0 : modified.toMillis();
  }

  public long getModifiedMillis() {
    return modifiedMillis;
  }

  public void setModifiedMillis(long modifiedMillis) {
    this.modifiedMillis = modifiedMillis;
  }
}
