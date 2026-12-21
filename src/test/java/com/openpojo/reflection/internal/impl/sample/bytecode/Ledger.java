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

package com.openpojo.reflection.internal.impl.sample.bytecode;

/**
 * getTotal() reads the field through a static nested helper the constructor handed the instance to.
 */
public class Ledger {
  private int total;
  private final Totals totals = new Totals(this);

  public int getTotal() {
    return totals.current();
  }

  static class Totals {
    private final Ledger ledger;

    Totals(Ledger ledger) {
      this.ledger = ledger;
    }

    int current() {
      return ledger.total;
    }
  }
}
