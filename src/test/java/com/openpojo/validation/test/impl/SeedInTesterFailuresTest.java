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

package com.openpojo.validation.test.impl;

import com.openpojo.random.RandomSource;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoNotDispatchingEquals;
import com.openpojo.validation.test.impl.sampleclasses.Bad_AGetterAndSetterClass;
import com.openpojo.validation.test.impl.sampleclasses.SerializableTest_SerializableWithNonSerializableField;
import com.openpojo.validation.test.impl.sampleclasses.ToStringTester_NotDispatchingToBusinessIdentity;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

public class SeedInTesterFailuresTest {

  @Test
  public void getterTesterFailureNamesTheSeed() {
    assertFailureNamesTheSeed(new GetterTester(), Bad_AGetterAndSetterClass.class);
  }

  @Test
  public void setterTesterFailureNamesTheSeed() {
    assertFailureNamesTheSeed(new SetterTester(), Bad_AGetterAndSetterClass.class);
  }

  @Test
  public void businessIdentityTesterFailureNamesTheSeed() {
    assertFailureNamesTheSeed(new BusinessIdentityTester(), ABusinessPojoNotDispatchingEquals.class);
  }

  @Test
  public void toStringTesterFailureNamesTheSeed() {
    assertFailureNamesTheSeed(new ToStringTester(), ToStringTester_NotDispatchingToBusinessIdentity.class);
  }

  @Test
  public void serializableTesterFailureNamesTheSeed() {
    assertFailureNamesTheSeed(new SerializableTester(), SerializableTest_SerializableWithNonSerializableField.class);
  }

  private static void assertFailureNamesTheSeed(Tester tester, Class<?> failing) {
    try {
      tester.run(PojoClassFactory.getPojoClass(failing));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(),
          containsString("(random values from ValidatorBuilder.withSeed(" + RandomSource.getSeed() + "L))"));
      return;
    }
    Assert.fail(tester.getClass().getSimpleName() + " should have failed on " + failing.getName());
  }
}
