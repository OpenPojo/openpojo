/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.test.impl.sampleclasses.AbstractFluentBuilder;
import com.openpojo.validation.test.impl.sampleclasses.SelfTypedSetters;
import com.openpojo.validation.test.impl.sampleclasses.SetterReturnsAnotherInstance;
import com.openpojo.validation.test.impl.sampleclasses.Withers_ChangesAnotherFieldOfBoth;
import com.openpojo.validation.test.impl.sampleclasses.Withers_ChangesTheOriginalToAnotherValue;
import com.openpojo.validation.test.impl.sampleclasses.Withers_ChangesTheOriginalToo;
import com.openpojo.validation.test.impl.sampleclasses.Withers_Good;
import com.openpojo.validation.test.impl.sampleclasses.Withers_OfAnAbstractClass;
import com.openpojo.validation.test.impl.sampleclasses.Withers_ReturnsACopyWithoutTheValue;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * A setter that returns another instance of its class is a wither: the value is checked on the instance it returns,
 * and the instance it was called on must keep its own.
 */
public class SetterTesterWitherTest {

  @Test
  public void passesWithersThatReturnANewInstanceWithTheValue() {
    new SetterTester().run(PojoClassFactory.getPojoClass(Withers_Good.class));
  }

  @Test
  public void comparesNoOtherFieldOfAWitherOrOfTheInstanceItReturns() {
    new SetterTester().run(PojoClassFactory.getPojoClass(Withers_ChangesAnotherFieldOfBoth.class));
  }

  @Test
  public void passesSettersOfAFieldOfTheClassItselfThatReturnTheNewOrTheOldValue() {
    new SetterTester().run(PojoClassFactory.getPojoClass(SelfTypedSetters.class));
  }

  @Test
  public void passesSettersOfAnAbstractBuilderThatReturnSelf() {
    new SetterTester().run(PojoClassFactory.getPojoClass(AbstractFluentBuilder.class));
  }

  @Test
  public void anAbstractClassHasNoWithers() {
    CommonCode.shouldFailTesterValidation(new SetterTester(), Withers_OfAnAbstractClass.class);
    assertFailureContains(Withers_OfAnAbstractClass.class, "Setter test failed");
  }

  @Test
  public void failsAWitherWhoseNewInstanceLacksTheValue() {
    CommonCode.shouldFailTesterValidation(new SetterTester(), Withers_ReturnsACopyWithoutTheValue.class);
    assertFailureContains(Withers_ReturnsACopyWithoutTheValue.class, "the instance it returned");
  }

  @Test
  public void aFailingWitherDoesNotPointToTheBytecodeCheck() {
    try {
      new SetterTester().run(PojoClassFactory.getPojoClass(Withers_ReturnsACopyWithoutTheValue.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), not(containsString("withAccessorsCheckedByBytecode")));
      return;
    }
    Assert.fail(Withers_ReturnsACopyWithoutTheValue.class + " passed SetterTester");
  }

  @Test
  public void failsAWitherThatAlsoChangesTheInstanceItWasCalledOn() {
    CommonCode.shouldFailTesterValidation(new SetterTester(), Withers_ChangesTheOriginalToAnotherValue.class);
    assertFailureContains(Withers_ChangesTheOriginalToAnotherValue.class, "the instance it was called on");
  }

  @Test
  public void aWitherThatAlsoSetsTheValueOnItsOwnInstanceIsTestedAsASetter() {
    new SetterTester().run(PojoClassFactory.getPojoClass(Withers_ChangesTheOriginalToo.class));
  }

  @Test
  public void passesASetterThatStoresItsValueAndReturnsAnotherInstance() {
    new SetterTester().run(PojoClassFactory.getPojoClass(SetterReturnsAnotherInstance.class));
  }

  private static void assertFailureContains(Class<?> clazz, String text) {
    try {
      new SetterTester().run(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString(text));
      return;
    }
    Assert.fail(clazz + " passed SetterTester");
  }
}
