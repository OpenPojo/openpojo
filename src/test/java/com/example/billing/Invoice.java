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

package com.example.billing;

import java.math.BigDecimal;

/**
 * An immutable class with a hand-written builder nested in it.
 */
public class Invoice {
  private final String number;
  private final BigDecimal amount;

  private Invoice(Builder builder) {
    this.number = builder.number;
    this.amount = builder.amount;
  }

  public String getNumber() {
    return number;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static class Builder {
    private String number;
    private BigDecimal amount;

    public Builder number(String number) {
      this.number = number;
      return this;
    }

    public Builder amount(BigDecimal amount) {
      this.amount = amount;
      return this;
    }

    public Invoice build() {
      return new Invoice(this);
    }
  }
}
