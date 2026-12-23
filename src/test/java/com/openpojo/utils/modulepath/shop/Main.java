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

package com.openpojo.utils.modulepath.shop;

import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.utils.modulepath.shop.model.Item;
import com.openpojo.utils.modulepath.shop.model.Price;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.NoInaccessibleFieldsRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.SetterTester;

/**
 * The program of the {@code shop} module: validates {@link Item} four ways and {@link Price} one way, and prints one
 * line for each, so the JVM that started it can read what each validator said where it ran.
 */
public final class Main {
  public static final String ROW = "ROW ";
  public static final String SEPARATOR = " | ";
  public static final String SETTER = "SetterTester";
  public static final String EQUALS = "EqualsAndHashCodeTester";
  public static final String EQUALS_WITH_RULE = "EqualsAndHashCodeTester with NoInaccessibleFieldsRule";
  public static final String EQUALS_SKIPPING_BOTH = "EqualsAndHashCodeTester told to skip both fields";
  public static final String EQUALS_OF_FINAL_FIELDS = "EqualsAndHashCodeTester on final fields";
  public static final String PASSED = "PASSED";

  private Main() {
  }

  public static void main(String[] args) {
    System.out.println(ROW + "OpenPojo" + SEPARATOR + moduleOf(ValidatorBuilder.class));
    System.out.println(ROW + "Item" + SEPARATOR + moduleOf(Item.class));
    row(SETTER, Item.class, ValidatorBuilder.create().with((Tester) new SetterTester()));
    row(EQUALS, Item.class, ValidatorBuilder.create().with((Tester) new EqualsAndHashCodeTester()));
    row(EQUALS_WITH_RULE, Item.class, ValidatorBuilder.create().with(new NoInaccessibleFieldsRule())
        .with((Tester) new EqualsAndHashCodeTester()));
    row(EQUALS_SKIPPING_BOTH, Item.class, ValidatorBuilder.create()
        .with((Tester) new EqualsAndHashCodeTester("name", "note")));
    row(EQUALS_OF_FINAL_FIELDS, Price.class, ValidatorBuilder.create().with((Tester) new EqualsAndHashCodeTester()));
  }

  private static void row(String label, Class<?> type, ValidatorBuilder builder) {
    String outcome = PASSED;
    try {
      builder.build().validate(PojoClassFactory.getPojoClass(type));
    } catch (Throwable failure) {
      outcome = String.valueOf(failure).replace('\r', ' ').replace('\n', ' ');
    }
    System.out.println(ROW + label + SEPARATOR + outcome);
  }

  /**
   * @return the name of the class's module, or "unnamed"; read through reflection, as Java 8 has no modules.
   */
  private static String moduleOf(Class<?> type) {
    try {
      Object module = Class.class.getMethod("getModule").invoke(type);
      Object name = module.getClass().getMethod("getName").invoke(module);
      return name == null ? "unnamed" : String.valueOf(name);
    } catch (Exception beforeJava9) {
      return "unnamed";
    }
  }
}
