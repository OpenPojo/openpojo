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

@SuppressWarnings("unused")
public class FinalFieldsNotFromArguments {
  private final String name;
  private final String upperName;
  private final boolean alwaysTrue;
  private final String joined;

  public FinalFieldsNotFromArguments(String name, boolean ignored, String other) {
    this.name = name;
    this.upperName = name == null ? null : name.toUpperCase();
    this.alwaysTrue = true;
    this.joined = name + other;
  }
}
