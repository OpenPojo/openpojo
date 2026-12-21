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
package com.example.tutorial;

import com.example.tutorial.mistakes.Money;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import org.junit.Test;

public class EqualsTest {
  // --8<-- [start:test]
  @Test
  public void moneyHasAWorkingEqualsAndHashCode() {
    ValidatorBuilder.create()
        .with(new EqualsAndHashCodeTester().strict()) // strict: every field must take part in equals
        .build()
        .validate("com.example.tutorial.money", new FilterPackageInfo());
  }
  // --8<-- [end:test]

  @Test
  public void aForgottenFieldFails() {
    String message = Failures.of(ValidatorBuilder.create().with(new EqualsAndHashCodeTester()).build(), Money.class);
    System.out.println("tutorial/equals: " + message);
    Failures.assertContains(message,
        "[com.example.tutorial.mistakes.Money] hashCode() changed with field [currency], which equals() ignores");
  }
}
