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

package com.openpojo.reflection.internal.impl.sample.lombok;

/**
 * Accessors as Lombok names them for a field whose second letter is upper case: getAField, not getaField.
 */
public class LombokStyleAccessors {
  private String aField;
  private boolean aFlag;
  private Boolean bFlag;

  public String getAField() {
    return aField;
  }

  public void setAField(String aField) {
    this.aField = aField;
  }

  public boolean isAFlag() {
    return aFlag;
  }

  public void setAFlag(boolean aFlag) {
    this.aFlag = aFlag;
  }

  public Boolean getBFlag() {
    return bFlag;
  }

  public void setBFlag(Boolean bFlag) {
    this.bFlag = bFlag;
  }
}
