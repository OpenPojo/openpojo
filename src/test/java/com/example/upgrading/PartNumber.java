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
package com.example.upgrading;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;

/**
 * Its no-argument constructor, kept for a JSON library, leaves the final key null, and the other one takes no random
 * text. So OpenPojo cannot make one that has its key.
 */
public class PartNumber {
  @BusinessKey
  private final String code;

  protected PartNumber() {
    code = null;
  }

  public PartNumber(String code) {
    if (code == null || !code.matches("PN-[0-9]{4}"))
      throw new IllegalArgumentException("not a part number: " + code);
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  @Override
  public boolean equals(Object other) {
    return BusinessIdentity.areEqual(this, other);
  }

  @Override
  public int hashCode() {
    return BusinessIdentity.getHashCode(this);
  }

  @Override
  public String toString() {
    return BusinessIdentity.toString(this);
  }
}
