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
 * Final fields with the getters and withers Lombok's @Getter and @With generate: getAField() and withAField(..) for
 * aField, isActive() and withActive(..) for isActive.
 */
public class LombokWithers {
  private final String name;
  private final int count;
  private final boolean isActive;
  private final String aField;

  public LombokWithers(String name, int count, boolean isActive, String aField) {
    this.name = name;
    this.count = count;
    this.isActive = isActive;
    this.aField = aField;
  }

  public String getName() {
    return name;
  }

  public int getCount() {
    return count;
  }

  public boolean isActive() {
    return isActive;
  }

  public String getAField() {
    return aField;
  }

  public LombokWithers withName(String name) {
    return new LombokWithers(name, count, isActive, aField);
  }

  public LombokWithers withCount(int count) {
    return new LombokWithers(name, count, isActive, aField);
  }

  public LombokWithers withActive(boolean isActive) {
    return new LombokWithers(name, count, isActive, aField);
  }

  public LombokWithers withAField(String aField) {
    return new LombokWithers(name, count, isActive, aField);
  }
}
