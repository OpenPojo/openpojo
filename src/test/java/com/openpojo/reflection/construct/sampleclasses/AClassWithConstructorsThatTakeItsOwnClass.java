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

package com.openpojo.reflection.construct.sampleclasses;

/**
 * Records which of its constructors made it. Two do not take this class and three do, and they are declared in the
 * reverse of the order OpenPojo lists them in.
 */
public class AClassWithConstructorsThatTakeItsOwnClass {
  private final String madeBy;

  public AClassWithConstructorsThatTakeItsOwnClass(final AClassWithConstructorsThatTakeItsOwnClass other,
                                                   final int age, final String name) {
    this.madeBy = "(itself, int, String)";
  }

  public AClassWithConstructorsThatTakeItsOwnClass(final AClassWithConstructorsThatTakeItsOwnClass other,
                                                   final int age) {
    this.madeBy = "(itself, int)";
  }

  public AClassWithConstructorsThatTakeItsOwnClass(final AClassWithConstructorsThatTakeItsOwnClass other) {
    this.madeBy = "(itself)";
  }

  public AClassWithConstructorsThatTakeItsOwnClass(final int age, final String name) {
    this.madeBy = "(int, String)";
  }

  public AClassWithConstructorsThatTakeItsOwnClass(final int age) {
    this.madeBy = "(int)";
  }

  public String getMadeBy() {
    return madeBy;
  }
}
