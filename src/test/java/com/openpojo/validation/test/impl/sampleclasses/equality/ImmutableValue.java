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

/**
 * Only final fields, set through its one constructor.
 */
public final class ImmutableValue {
  private final String currency;
  private final long cents;

  public ImmutableValue(String currency, long cents) {
    this.currency = currency;
    this.cents = cents;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof ImmutableValue))
      return false;
    ImmutableValue that = (ImmutableValue) other;
    return cents == that.cents && currency.equals(that.currency);
  }

  @Override
  public int hashCode() {
    return currency.hashCode() * 31 + (int) (cents ^ (cents >>> 32));
  }
}
