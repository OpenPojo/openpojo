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

package com.openpojo.reflection.construct.sampleclasses;

import java.math.BigDecimal;

/**
 * Records which of its constructors made it. Two take one argument and three take two, and they are declared in the
 * reverse of the order OpenPojo lists them in.
 */
public class AClassWithConstructorsOfOneLength {
  private final String madeBy;

  public AClassWithConstructorsOfOneLength(BigDecimal amount, int number) {
    madeBy = "(BigDecimal, int)";
  }

  public AClassWithConstructorsOfOneLength(String text, long number) {
    madeBy = "(String, long)";
  }

  public AClassWithConstructorsOfOneLength(String text, int number) {
    madeBy = "(String, int)";
  }

  public AClassWithConstructorsOfOneLength(BigDecimal amount) {
    madeBy = "(BigDecimal)";
  }

  public AClassWithConstructorsOfOneLength(String text) {
    madeBy = "(String)";
  }

  public String getMadeBy() {
    return madeBy;
  }
}
