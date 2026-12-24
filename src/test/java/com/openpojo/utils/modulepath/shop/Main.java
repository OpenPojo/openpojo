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

import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.utils.modulepath.shop.model.Brand;
import com.openpojo.utils.modulepath.shop.model.Item;
import com.openpojo.utils.modulepath.shop.model.Price;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.NoInaccessibleFieldsRule;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.SetterTester;

/**
 * The program of the {@code shop} module: validates {@link Item} four ways, {@link Price} and {@link Brand} one way
 * each, writes a final field of a {@link Price}, and prints one line for each, so the JVM that started it can read
 * what each said where it ran.
 */
public final class Main {
  public static final String ROW = "ROW ";
  public static final String SEPARATOR = " | ";
  public static final String SETTER = "SetterTester";
  public static final String EQUALS = "EqualsAndHashCodeTester";
  public static final String EQUALS_WITH_RULE = "EqualsAndHashCodeTester with NoInaccessibleFieldsRule";
  public static final String EQUALS_SKIPPING_BOTH = "EqualsAndHashCodeTester told to skip both fields";
  public static final String EQUALS_OF_FINAL_FIELDS = "EqualsAndHashCodeTester on final fields";
  public static final String EQUALS_OF_AN_INHERITED_FIELD = "EqualsAndHashCodeTester on an inherited field";
  public static final String FINAL_FIELD_WRITE = "PojoField.set on a final field";
  public static final String PASSED = "PASSED";
  public static final String WRITTEN = "WRITTEN";

  private Main() {
  }

  public static void main(String[] args) {
    System.out.println(ROW + "OpenPojo" + SEPARATOR + moduleOf(ValidatorBuilder.class));
    System.out.println(ROW + "Item" + SEPARATOR + moduleOf(Item.class));
    row(SETTER, Item.class, ValidatorBuilder.create().with(new SetterTester()));
    row(EQUALS, Item.class, ValidatorBuilder.create().with(new EqualsAndHashCodeTester()));
    row(EQUALS_WITH_RULE, Item.class, ValidatorBuilder.create().with(new NoInaccessibleFieldsRule())
        .with(new EqualsAndHashCodeTester()));
    row(EQUALS_SKIPPING_BOTH, Item.class, ValidatorBuilder.create().with(new EqualsAndHashCodeTester("name", "note")));
    row(EQUALS_OF_FINAL_FIELDS, Price.class, ValidatorBuilder.create().with(new EqualsAndHashCodeTester()));
    row(EQUALS_OF_AN_INHERITED_FIELD, Brand.class, ValidatorBuilder.create().with(new EqualsAndHashCodeTester()));
    System.out.println(ROW + FINAL_FIELD_WRITE + SEPARATOR + writeTheCurrencyOfAPrice());
  }

  private static String writeTheCurrencyOfAPrice() {
    Price price = new Price("EUR", 1);
    try {
      for (PojoField field : PojoClassFactory.getPojoClass(Price.class).getPojoFields())
        if (field.getName().equals("currency"))
          field.set(price, "USD");
    } catch (Throwable failure) {
      return inOneLine(failure);
    }
    return "USD".equals(price.getCurrency()) ? WRITTEN : "currency is still " + price.getCurrency();
  }

  private static void row(String label, Class<?> type, ValidatorBuilder builder) {
    String outcome = PASSED;
    try {
      builder.build().validate(PojoClassFactory.getPojoClass(type));
    } catch (Throwable failure) {
      outcome = inOneLine(failure);
    }
    System.out.println(ROW + label + SEPARATOR + outcome);
  }

  private static String inOneLine(Throwable failure) {
    return String.valueOf(failure).replace('\r', ' ').replace('\n', ' ');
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
