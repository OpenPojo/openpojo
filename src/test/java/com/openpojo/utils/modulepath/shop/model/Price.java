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

package com.openpojo.utils.modulepath.shop.model;

/**
 * A class without a defect, whose fields are final and set by its constructor.
 */
public class Price {
  private final String currency;
  private final long cents;

  public Price(String currency, long cents) {
    this.currency = currency;
    this.cents = cents;
  }

  public String getCurrency() {
    return currency;
  }

  public long getCents() {
    return cents;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Price && cents == ((Price) other).cents
        && (currency == null ? ((Price) other).currency == null : currency.equals(((Price) other).currency));
  }

  @Override
  public int hashCode() {
    return (currency == null ? 0 : currency.hashCode()) * 31 + (int) (cents ^ cents >>> 32);
  }
}
