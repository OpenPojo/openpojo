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

package com.openpojo.validation.test.impl.sampleclasses.normalising;

/**
 * Keeps at most the first eight characters of its argument.
 */
public final class AShortCode {
  private static final int LENGTH = 8;
  private final String code;

  public AShortCode(String code) {
    this.code = code.length() > LENGTH ? code.substring(0, LENGTH) : code;
  }

  public String getCode() {
    return code;
  }
}
