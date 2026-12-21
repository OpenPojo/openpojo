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

package com.openpojo.reflection.internal.impl;

import java.util.Arrays;
import java.util.Locale;

import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.cache.PojoCache;
import com.openpojo.reflection.utils.AttributeHelper;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import static com.openpojo.validation.CommonCode.field;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * In Turkish and Azerbaijani the upper case of i is a dotted capital I, not I. The accessors of a field are found by
 * the same names whatever the default locale (#282).
 */
@RunWith(Parameterized.class)
public class PojoFieldAccessorsLocaleTest {

  @Parameterized.Parameters(name = "{0}")
  public static Iterable<String> languages() {
    return Arrays.asList("en", "tr", "az");
  }

  private final Locale locale;

  public PojoFieldAccessorsLocaleTest(String language) {
    this.locale = Locale.forLanguageTag(language);
  }

  @Test
  public void findsTheAccessorsOfAFieldStartingWithI() {
    underTheLocale(() -> {
      assertAccessors(field(WithI.class, "id"), "getId", "setId");
    });
  }

  @Test
  public void findsTheAccessorsOfABooleanNamedIs() {
    underTheLocale(() -> {
      assertAccessors(field(WithI.class, "isOpen"), "isOpen", "setOpen");
    });
  }

  @Test
  public void findsTheAccessorsOfAPrefixedFieldStartingWithI() {
    underTheLocale(() -> {
      AttributeHelper.registerFieldPrefix("m_");
      assertAccessors(field(WithI.class, "m_index"), "getIndex", "setIndex");
    });
  }

  @Test
  public void aClassWithItsAccessorsPassesTheRulesAndTesters() {
    underTheLocale(() -> {
      ValidatorBuilder.create()
          .withFieldPrefix("m_")
          .with(new GetterMustExistRule(), new SetterMustExistRule())
          .with(new GetterTester(), new SetterTester())
          .build()
          .validate(PojoClassFactory.getPojoClass(WithI.class));
    });
  }

  @Test
  public void aGetterThatDoesNotReturnTheFieldFailsTheGetterTester() {
    underTheLocale(() -> {
      CommonCode.shouldFailTesterValidation(new GetterTester(), WithBrokenAccessors.class);
    });
  }

  @Test
  public void aSetterThatDoesNotStoreTheValueFailsTheSetterTester() {
    underTheLocale(() -> {
      CommonCode.shouldFailTesterValidation(new SetterTester(), WithBrokenAccessors.class);
    });
  }

  /**
   * The cache keeps a PojoClass with the accessors found when it was built, so it is cleared for each locale.
   */
  private void underTheLocale(Runnable check) {
    Locale before = Locale.getDefault();
    Locale displayBefore = Locale.getDefault(Locale.Category.DISPLAY);
    Locale formatBefore = Locale.getDefault(Locale.Category.FORMAT);
    Locale.setDefault(locale);
    PojoCache.clear();
    try {
      check.run();
    } finally {
      Locale.setDefault(before);
      Locale.setDefault(Locale.Category.DISPLAY, displayBefore);
      Locale.setDefault(Locale.Category.FORMAT, formatBefore);
      AttributeHelper.clearRegistry();
      PojoCache.clear();
    }
  }

  private static void assertAccessors(PojoField field, String getter, String setter) {
    assertThat("getter of " + field, field.hasGetter(), is(true));
    assertThat("setter of " + field, field.hasSetter(), is(true));
    assertThat(field.getGetter().getName(), is(getter));
    assertThat(field.getSetter().getName(), is(setter));
  }

  @SuppressWarnings("unused")
  public static class WithI {
    private String id;
    private boolean isOpen;
    private String m_index;

    public String getId() {
      return id;
    }

    public void setId(String id) {
      this.id = id;
    }

    public boolean isOpen() {
      return isOpen;
    }

    public void setOpen(boolean open) {
      isOpen = open;
    }

    public String getIndex() {
      return m_index;
    }

    public void setIndex(String index) {
      m_index = index;
    }
  }

  @SuppressWarnings("unused")
  public static class WithBrokenAccessors {
    private String id;

    public String getId() {
      return "not the field";
    }

    public void setId(String id) {
    }
  }
}
