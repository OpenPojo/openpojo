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

package com.openpojo.reflection.internal.impl.sample.barename.broken;

/**
 * count is static with static bare-name accessors; total is static with instance methods of the same name.
 */
public class StaticFieldsAndBareNames {
  private static int count;
  private static int total;

  public static int count() {
    return count;
  }

  public static void count(int count) {
    StaticFieldsAndBareNames.count = count;
  }

  public int total() {
    return total;
  }

  public void total(int total) {
    StaticFieldsAndBareNames.total = total;
  }
}
