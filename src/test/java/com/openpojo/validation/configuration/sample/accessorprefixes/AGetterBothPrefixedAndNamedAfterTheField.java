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

package com.openpojo.validation.configuration.sample.accessorprefixes;

/**
 * hasName() is named after the field hasName, and with the field prefix has and the getter prefix has it is also the
 * prefixed getter has + Name. It returns the wrong field, so GetterTester fails it.
 */
public class AGetterBothPrefixedAndNamedAfterTheField {
  private String hasName;
  private String other;

  public String hasName() {
    return other;
  }

  public String hasOther() {
    return other;
  }
}
