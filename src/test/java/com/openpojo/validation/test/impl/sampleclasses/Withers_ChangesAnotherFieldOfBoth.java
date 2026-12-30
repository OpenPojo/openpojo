/*
 * Copyright (c) 2010-2027 Osman Shoukry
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
 * setName(..) is a wither that returns an instance with the name and leaves this one's name alone, as it must. What it
 * does to the other field no test of the setter looks at: it counts its calls on this instance, and the instance it
 * returns starts at none.
 */
public class Withers_ChangesAnotherFieldOfBoth {
  private String name;
  private int calls;

  public Withers_ChangesAnotherFieldOfBoth() {
  }

  private Withers_ChangesAnotherFieldOfBoth(String name) {
    this.name = name;
  }

  public String getName() {
    return name;
  }

  public Withers_ChangesAnotherFieldOfBoth setName(String name) {
    calls++;
    return new Withers_ChangesAnotherFieldOfBoth(name);
  }

  public int getCalls() {
    return calls;
  }
}
