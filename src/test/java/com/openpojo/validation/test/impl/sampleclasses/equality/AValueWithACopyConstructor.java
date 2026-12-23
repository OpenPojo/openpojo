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

package com.openpojo.validation.test.impl.sampleclasses.equality;

import java.math.BigDecimal;

/**
 * A value with a copy constructor beside its other constructor of one parameter. By the names of their parameter
 * types the copy constructor would come first: this class's name is before {@code java.math.BigDecimal}.
 */
public class AValueWithACopyConstructor {
  private BigDecimal amount;

  public AValueWithACopyConstructor(final BigDecimal amount) {
    this.amount = amount;
  }

  public AValueWithACopyConstructor(final AValueWithACopyConstructor other) {
    this.amount = other.amount;
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof AValueWithACopyConstructor && amount.equals(((AValueWithACopyConstructor) other).amount);
  }

  @Override
  public int hashCode() {
    return amount.hashCode();
  }
}
