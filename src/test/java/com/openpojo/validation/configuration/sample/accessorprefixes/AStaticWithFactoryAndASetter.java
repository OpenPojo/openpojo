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

package com.openpojo.validation.configuration.sample.accessorprefixes;

/**
 * withName(..) is a static factory, not the setter of the instance field name; setName(..) is. fetchName() is a static
 * method, not its getter; getName() is.
 */
public class AStaticWithFactoryAndASetter {
  private String name;

  public static AStaticWithFactoryAndASetter withName(String name) {
    AStaticWithFactoryAndASetter made = new AStaticWithFactoryAndASetter();
    made.name = name;
    return made;
  }

  public static String fetchName() {
    return "static";
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }
}
