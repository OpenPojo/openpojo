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
 * Records which of its two constructors made it. Both take one parameter, and by the names of their parameter types
 * the copy constructor would come first: this class's name is before {@code java.math.BigDecimal}.
 */
public abstract class AnAbstractClassWithACopyConstructor {
  private final String madeBy;
  private final BigDecimal amount;

  public AnAbstractClassWithACopyConstructor(final BigDecimal amount) {
    this.madeBy = "(BigDecimal)";
    this.amount = amount;
  }

  public AnAbstractClassWithACopyConstructor(final AnAbstractClassWithACopyConstructor other) {
    this.madeBy = "copy of " + other.madeBy;
    this.amount = other.amount;
  }

  public String getMadeBy() {
    return madeBy;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public abstract String getSomething();
}
