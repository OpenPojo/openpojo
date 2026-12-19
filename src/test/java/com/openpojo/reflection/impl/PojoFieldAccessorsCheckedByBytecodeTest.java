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

package com.openpojo.reflection.impl;

import java.util.Collections;

import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.sample.bytecode.GetSizeCountsAndSizeReturnsTheField;
import com.openpojo.reflection.impl.sample.bytecode.ItemsWithAGetSize;
import com.openpojo.registry.ScopedConfiguration;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.sampleclasses.Bad_AGetterAndSetterClass;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

public class PojoFieldAccessorsCheckedByBytecodeTest {

  @Test
  public void aGetXThatNeverReadsTheFieldIsItsGetterByDefault() {
    assertThat(field(ItemsWithAGetSize.class, "size").getGetter().getName(), is("getSize"));

    CommonCode.shouldFailTesterValidation(new GetterTester(), ItemsWithAGetSize.class);
  }

  @Test
  public void aGetXThatNeverReadsTheFieldIsNotItsGetterUnderTheBytecodeCheck() {
    assertThat(fieldCheckedByBytecode(ItemsWithAGetSize.class, "size").hasGetter(), is(false));

    ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(ItemsWithAGetSize.class));
    try {
      ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterMustExistRule()).build()
          .validate(PojoClassFactory.getPojoClass(ItemsWithAGetSize.class));
    } catch (AssertionError expected) {
      return;
    }
    throw new AssertionError("GetterMustExistRule passed a field whose only getter never reads it");
  }

  @Test
  public void underTheBytecodeCheckTheNextCandidateThatReadsTheFieldIsItsGetter() {
    assertThat(field(GetSizeCountsAndSizeReturnsTheField.class, "size").getGetter().getName(), is("getSize"));
    assertThat(fieldCheckedByBytecode(GetSizeCountsAndSizeReturnsTheField.class, "size").getGetter().getName(),
        is("size"));

    ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(GetSizeCountsAndSizeReturnsTheField.class));
  }

  @Test
  public void aGetXThatFailsPointsToTheBytecodeCheck() {
    try {
      new GetterTester().run(PojoClassFactory.getPojoClass(ItemsWithAGetSize.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("If [getSize()] is not the getter of field [size], validate with"
          + " ValidatorBuilder.withAccessorsCheckedByBytecode()"));
      return;
    }
    Assert.fail(ItemsWithAGetSize.class + " passed GetterTester");
  }

  @Test
  public void underTheBytecodeCheckAFailingGetXHasNoHint() {
    try {
      ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(Bad_AGetterAndSetterClass.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), not(containsString("withAccessorsCheckedByBytecode")));
      return;
    }
    Assert.fail(Bad_AGetterAndSetterClass.class + " passed GetterTester");
  }

  static PojoField fieldCheckedByBytecode(Class<?> clazz, String fieldName) {
    ScopedConfiguration previous = new ScopedConfiguration(Collections.<RandomGenerator>emptyList(),
        Collections.<String>emptyList(), null, true).enter();
    try {
      return field(clazz, fieldName);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  static PojoField field(Class<?> clazz, String fieldName) {
    for (PojoField pojoField : PojoClassFactory.getPojoClass(clazz).getPojoFields())
      if (pojoField.getName().equals(fieldName))
        return pojoField;
    throw new AssertionError("No field " + fieldName + " in " + clazz);
  }
}
