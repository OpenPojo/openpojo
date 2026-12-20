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
 * hasAFlag() is Lombok's form of the getter of aFlag for the getter prefix has, where JavaBeans names it hasaFlag().
 */
public class ALombokStyleHasGetter {
  private boolean aFlag;

  public boolean hasAFlag() {
    return aFlag;
  }

  public void setaFlag(boolean aFlag) {
    this.aFlag = aFlag;
  }
}
