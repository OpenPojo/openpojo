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

package com.openpojo.issues.issue104;

import com.openpojo.issues.issue104.sample.ClassWithPrefixedBoolean_mIsDefault;
import com.openpojo.issues.issue104.sample.ClassWithPrefixedBoolean_prefixIsX;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.cache.PojoCache;
import com.openpojo.reflection.utils.AttributeHelper;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * A boolean field named with a registered prefix and then "is" (prefixIsX, mIsDefault) finds its isX() getter and
 * setX() setter, as an unprefixed isX field does. Reported in #104; the first fix was proposed in #106.
 */
public class IssueTest {

  @Before
  public void setUp() {
    PojoCache.clear();
  }

  @After
  public void tearDown() {
    AttributeHelper.clearRegistry();
    PojoCache.clear();
  }

  @Test
  public void shouldFindIsGetterForPrefixedBooleanStartingWithIs() {
    AttributeHelper.registerFieldPrefix("prefix");
    PojoField field = onlyField(ClassWithPrefixedBoolean_prefixIsX.class);

    assertThat(field.hasGetter(), is(true));
    assertThat(field.getGetter().getName(), is("isX"));
    assertThat(field.getSetter().getName(), is("setIsX"));
  }

  @Test
  public void shouldFindIsGetterAndSetterWithoutIsForPrefixedBooleanStartingWithIs() {
    AttributeHelper.registerFieldPrefix("m");
    PojoField field = onlyField(ClassWithPrefixedBoolean_mIsDefault.class);

    assertThat(field.getGetter().getName(), is("isDefault"));
    assertThat(field.getSetter().getName(), is("setDefault"));
  }

  @Test
  public void shouldValidatePrefixedBooleansStartingWithIs() {
    AttributeHelper.registerFieldPrefix("prefix");
    AttributeHelper.registerFieldPrefix("m");

    ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .build()
        .validate(PojoClassFactory.getPojoClasses(ClassWithPrefixedBoolean_prefixIsX.class.getPackage().getName()));
  }

  private static PojoField onlyField(Class<?> clazz) {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);
    assertThat(pojoClass.getPojoFields().size(), is(1));
    return pojoClass.getPojoFields().get(0);
  }
}
