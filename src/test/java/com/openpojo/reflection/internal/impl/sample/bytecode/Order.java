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

import java.util.ArrayList;
import java.util.List;

/**
 * Getters that use classes nested in Order: two never read their field, as a cast to a nested value type or a call
 * of its method runs none of Order's code; two do, through a nested helper handed this, and through an inner class.
 */
public class Order {
  private final List<Line> lines = new ArrayList<Line>();
  private final Helper helper = new Helper();
  private Kind kind = Kind.SMALL;
  private int total;
  private int rank;
  private int count;
  private int sum;

  public int getTotal() {
    int quantities = 0;
    for (Line line : lines)
      quantities += line.quantity();
    return quantities;
  }

  public int getRank() {
    switch (kind) {
      case SMALL:
        return 1;
      default:
        return 2;
    }
  }

  public int getCount() {
    return Counter.countOf(this);
  }

  public int getSum() {
    return helper.sum();
  }

  public static class Line {
    private final int quantity;

    public Line(int quantity) {
      this.quantity = quantity;
    }

    public int quantity() {
      return quantity;
    }
  }

  public enum Kind {
    SMALL, LARGE
  }

  static class Counter {
    static int countOf(Order order) {
      return order.count;
    }
  }

  class Helper {
    int sum() {
      return sum;
    }
  }
}
