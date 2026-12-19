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

/**
 * setName(..) and count(..) are withers: each returns a new instance with the value and leaves this one alone.
 */
public class Withers_Good {
  private String name;
  private int count;

  public Withers_Good() {
  }

  private Withers_Good(String name, int count) {
    this.name = name;
    this.count = count;
  }

  public String getName() {
    return name;
  }

  public Withers_Good setName(String name) {
    return new Withers_Good(name, count);
  }

  public int count() {
    return count;
  }

  public Withers_Good count(int count) {
    return new Withers_Good(name, count);
  }
}
