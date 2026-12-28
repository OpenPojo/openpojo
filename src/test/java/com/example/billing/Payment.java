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
 * Written out as Lombok 1.18.46 generates a class with two final fields that carries {@code @Getter} and
 * {@code @Builder}: the build of these samples does not have Lombok.
 */
public class Payment {
  private final String reference;
  private final BigDecimal amount;

  Payment(String reference, BigDecimal amount) {
    this.reference = reference;
    this.amount = amount;
  }

  public static PaymentBuilder builder() {
    return new PaymentBuilder();
  }

  public String getReference() {
    return this.reference;
  }

  public BigDecimal getAmount() {
    return this.amount;
  }

  public static class PaymentBuilder {
    private String reference;
    private BigDecimal amount;

    PaymentBuilder() {
    }

    public PaymentBuilder reference(String reference) {
      this.reference = reference;
      return this;
    }

    public PaymentBuilder amount(BigDecimal amount) {
      this.amount = amount;
      return this;
    }

    public Payment build() {
      return new Payment(this.reference, this.amount);
    }

    @Override
    public String toString() {
      return "Payment.PaymentBuilder(reference=" + this.reference + ", amount=" + this.amount + ")";
    }
  }
}
