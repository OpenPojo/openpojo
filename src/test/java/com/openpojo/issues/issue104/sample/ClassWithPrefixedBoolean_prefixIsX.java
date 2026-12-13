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

package com.openpojo.issues.issue104.sample;

/**
 * The accessors of a prefixed boolean field use the name with the prefix stripped: isX() and setIsX(...).
 *
 * @author Francisco Noriega
 */
public class ClassWithPrefixedBoolean_prefixIsX {
  private boolean prefixIsX;

  public boolean isX() {
    return prefixIsX;
  }

  public void setIsX(boolean isX) {
    this.prefixIsX = isX;
  }
}
