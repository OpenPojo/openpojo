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
 * withName(..) never writes the field name, so a validator that checks accessors by bytecode passes it over for
 * name(..), which writes it, but not the value it was given.
 */
public class AWithThatNeverWritesAndABareSetter {
  private String name;
  private final List<String> requested = new ArrayList<String>();

  public String getName() {
    return name;
  }

  public AWithThatNeverWritesAndABareSetter withName(String name) {
    requested.add(name);
    return this;
  }

  public void name(String name) {
    this.name = name + "!";
  }
}
