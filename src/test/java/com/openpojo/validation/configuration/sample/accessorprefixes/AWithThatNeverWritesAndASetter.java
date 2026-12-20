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

import java.util.ArrayList;
import java.util.List;

/**
 * withName(..) logs the name and never writes the field name, so a validator that checks accessors by bytecode passes
 * it over for setName(..).
 */
public class AWithThatNeverWritesAndASetter {
  private String name;
  private final List<String> requested = new ArrayList<String>();

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public AWithThatNeverWritesAndASetter withName(String name) {
    requested.add(name);
    return this;
  }
}
