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

package com.openpojo.utils.unloadable.identity;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.utils.unloadable.vendor.Money;

/**
 * Holds a business key, and a method that takes a type which goes missing: its fields can still be read, its methods
 * cannot.
 */
public class MethodParent {
  @BusinessKey
  private final String tenant;

  public MethodParent(String tenant) {
    this.tenant = tenant;
  }

  public void pay(Money amount) {
  }
}
