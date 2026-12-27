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

package com.openpojo.validation.rule.impl;

import java.lang.reflect.Modifier;
import java.time.LocalDate;

import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.sampleclasses.NoStaticExceptFinalDoesClass;
import org.junit.Assert;
import org.junit.Test;

public class NoInaccessibleFieldsRuleTest {
  private final Rule rule = new NoInaccessibleFieldsRule();

  @Test
  public void shouldPassAClassOnTheClassPath() {
    CommonCode.shouldPassRuleValidation(rule, new Class<?>[] { NoStaticExceptFinalDoesClass.class });
  }

  @Test
  public void shouldFailAClassInAPackageTheJdkDoesNotOpenFromJdk16() {
    if (JavaRuntime.featureVersion() < 16)
      CommonCode.shouldPassRuleValidation(rule, new Class<?>[] { LocalDate.class });
    else
      CommonCode.shouldFailRuleValidation(rule, new Class<?>[] { LocalDate.class });
  }

  @Test
  public void cannotBeExtended() {
    Assert.assertTrue(Modifier.isFinal(NoInaccessibleFieldsRule.class.getModifiers()));
  }
}
