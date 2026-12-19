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
 * The constructor gives number the next value of a sequence; equals ignores it and hashCode uses it.
 */
public class HashesItsSequenceNumber {
  private static int next;
  private final int number;
  private String name;

  public HashesItsSequenceNumber() {
    synchronized (HashesItsSequenceNumber.class) {
      this.number = next++;
    }
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof HashesItsSequenceNumber
        && String.valueOf(name).equals(String.valueOf(((HashesItsSequenceNumber) other).name));
  }

  @Override
  public int hashCode() {
    return number;
  }
}
