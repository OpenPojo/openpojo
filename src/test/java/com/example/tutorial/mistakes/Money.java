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
package com.example.tutorial.mistakes;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

public final class Money {
  private final BigDecimal amount;
  private final Currency currency;

  public Money(BigDecimal amount, Currency currency) {
    this.amount = amount;
    this.currency = currency;
  }

  // --8<-- [start:getter]
  public BigDecimal getAmount() {
    return amount.setScale(2, java.math.RoundingMode.HALF_UP); // rounds what it stores
  }
  // --8<-- [end:getter]

  public Currency getCurrency() {
    return currency;
  }

  // --8<-- [start:equals]
  @Override
  public boolean equals(Object other) {
    if (!(other instanceof Money))
      return false;
    Money that = (Money) other;
    return Objects.equals(amount, that.amount); // currency forgotten
  }

  @Override
  public int hashCode() {
    return Objects.hash(amount, currency);
  }
  // --8<-- [end:equals]
}
