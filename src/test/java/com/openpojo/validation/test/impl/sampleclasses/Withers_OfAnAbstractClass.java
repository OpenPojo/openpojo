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
 * setName(..) returns another instance with the name and leaves this one alone, as a wither does. The class is
 * abstract, and an abstract class has no withers: the setter is checked on the instance it was called on, and fails.
 */
public abstract class Withers_OfAnAbstractClass {
  private String name;

  public String getName() {
    return name;
  }

  public Withers_OfAnAbstractClass setName(String name) {
    Withers_OfAnAbstractClass copy = new Concrete();
    copy.name = name;
    return copy;
  }

  public abstract String kind();

  private static final class Concrete extends Withers_OfAnAbstractClass {
    @Override
    public String kind() {
      return "concrete";
    }
  }
}
