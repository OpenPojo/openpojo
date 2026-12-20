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
 * withGreeting(..) is a static factory, not the setter of the static field greeting.
 */
public class AStaticFieldAndAStaticFactory {
  private static final String greeting = "hi";
  private final String text;

  public AStaticFieldAndAStaticFactory(String text) {
    this.text = text;
  }

  public static AStaticFieldAndAStaticFactory withGreeting(String greeting) {
    return new AStaticFieldAndAStaticFactory(greeting);
  }

  public static String getGreeting() {
    return greeting;
  }

  public String getText() {
    return text;
  }
}
