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

package com.openpojo.validation.violations;

import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.NoFieldShadowingRule;
import com.openpojo.validation.rule.impl.NoPrimitivesRule;
import com.openpojo.validation.rule.impl.NoPublicFieldsExceptStaticFinalRule;
import com.openpojo.validation.rule.impl.NoPublicFieldsRule;
import com.openpojo.validation.rule.impl.NoStaticExceptFinalRule;
import com.openpojo.validation.rule.impl.SerializableMustHaveSerialVersionUIDRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.violations.sample.ABadSerialVersionUID;
import com.openpojo.validation.violations.sample.ThreeMissingGetters;
import com.openpojo.validation.violations.sample.TwoMissingSetters;
import com.openpojo.validation.violations.sample.TwoPrimitives;
import com.openpojo.validation.violations.sample.TwoPublicFields;
import com.openpojo.validation.violations.sample.TwoShadowingFields;
import com.openpojo.validation.violations.sample.TwoStaticNonFinals;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;

public class BuiltInRulesReportEveryFieldTest {

  @Test
  public void getterMustExist() {
    assertReports(3, new GetterMustExistRule(), ThreeMissingGetters.class);
  }

  @Test
  public void setterMustExist() {
    assertReports(2, new SetterMustExistRule(), TwoMissingSetters.class);
  }

  @Test
  public void noPrimitives() {
    assertReports(2, new NoPrimitivesRule(), TwoPrimitives.class);
  }

  @Test
  public void noStaticExceptFinal() {
    assertReports(2, new NoStaticExceptFinalRule(), TwoStaticNonFinals.class);
  }

  @Test
  public void noPublicFields() {
    assertReports(2, new NoPublicFieldsRule(), TwoPublicFields.class);
  }

  @Test
  public void noPublicFieldsExceptStaticFinal() {
    assertReports(2, new NoPublicFieldsExceptStaticFinalRule(), TwoPublicFields.class);
  }

  @Test
  public void noFieldShadowing() {
    assertReports(2, new NoFieldShadowingRule(), TwoShadowingFields.class);
  }

  @Test
  public void serialVersionUIDWithTheWrongCaseModifiersAndType() {
    assertReports(3, new SerializableMustHaveSerialVersionUIDRule(), ABadSerialVersionUID.class);
  }

  private static void assertReports(int violations, Rule rule, Class<?> clazz) {
    try {
      rule.evaluate(PojoClassFactory.getPojoClass(clazz));
      Assert.fail(rule + " should have failed on " + clazz);
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), startsWith(violations + " violations in 1 class:"));
    }
  }
}
