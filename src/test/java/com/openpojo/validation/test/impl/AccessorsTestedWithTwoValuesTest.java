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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.AFinalFieldOfATypeThatStopsVarying;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.AFinalFieldThatStopsVarying;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.AFinalFieldWhoseConstructorRefusesAnotherValue;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.Booleans;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.BoxedBooleans;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.BuiltThroughArguments;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.CalledTwice;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.NormalisingSetters;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.OneValue;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.TwoConstantEnums;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

/**
 * GetterTester and SetterTester test each accessor with two values that differ, so a wrong accessor of a boolean, a
 * Boolean or a two-constant enum fails on every seed, where one random value let it pass on about half of them.
 */
public class AccessorsTestedWithTwoValuesTest {
  private static final int SEEDS = 300;

  @Test
  public void aSetterThatStoresNothingFailsOnEverySeed() {
    assertFailsOnEverySeed(new SetterTester(), Booleans.EmptySetter.class, Booleans.EmptySetterOfASetField.class,
        BoxedBooleans.EmptySetter.class, BoxedBooleans.EmptySetterOfASetField.class,
        TwoConstantEnums.EmptySetter.class, TwoConstantEnums.EmptySetterOfASetField.class);
  }

  @Test
  public void aSetterThatStoresAConstantFailsOnEverySeed() {
    assertFailsOnEverySeed(new SetterTester(), Booleans.ConstantSetter.class, BoxedBooleans.ConstantSetter.class,
        TwoConstantEnums.ConstantSetter.class);
  }

  @Test
  public void aGetterThatReturnsAConstantFailsOnEverySeed() {
    assertFailsOnEverySeed(new GetterTester(), Booleans.ConstantGetter.class, BoxedBooleans.ConstantGetter.class,
        TwoConstantEnums.ConstantGetter.class);
  }

  @Test
  public void aGetterOfAFinalFieldThatReturnsAConstantFailsOnEverySeed() {
    assertFailsOnEverySeed(new GetterTester(), Booleans.ConstantGetterOfAFinalField.class,
        BoxedBooleans.ConstantGetterOfAFinalField.class, TwoConstantEnums.ConstantGetterOfAFinalField.class);
  }

  @Test
  public void aGetterOfAFinalFieldThatReturnsAnotherFinalFieldFailsOnEverySeed() {
    assertFailsOnEverySeed(new GetterTester(), Booleans.GetterOfAnotherFinalField.class,
        BoxedBooleans.GetterOfAnotherFinalField.class, TwoConstantEnums.GetterOfAnotherFinalField.class);
  }

  @Test
  public void gettersThatReadEachOthersFieldFailOnEverySeed() {
    assertFailsOnEverySeed(new GetterTester(), Booleans.SwappedAccessors.class, BoxedBooleans.SwappedAccessors.class,
        TwoConstantEnums.SwappedAccessors.class);
  }

  @Test
  public void settersThatWriteEachOthersFieldFailOnEverySeed() {
    assertFailsOnEverySeed(new SetterTester(), Booleans.SwappedAccessors.class, BoxedBooleans.SwappedAccessors.class,
        TwoConstantEnums.SwappedAccessors.class);
  }

  @Test
  public void aWitherThatIgnoresItsArgumentFailsOnEverySeed() {
    assertFailsOnEverySeed(new SetterTester(), Booleans.WitherIgnoringItsArgument.class,
        BoxedBooleans.WitherIgnoringItsArgument.class, TwoConstantEnums.WitherIgnoringItsArgument.class);
  }

  @Test
  public void wrongAccessorsOfAClassBuiltThroughRandomArgumentsFailOnEverySeed() {
    assertFailsOnEverySeed(new SetterTester(), BuiltThroughArguments.EmptySetter.class);
    assertFailsOnEverySeed(new GetterTester(), BuiltThroughArguments.GetterOfAnotherField.class);
  }

  @Test
  public void aSetterThatRefusesASecondCallFailsWithWhatItThrew() {
    try {
      new SetterTester().run(getPojoClass(CalledTwice.SetterRefusingASecondCall.class));
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("threw java.lang.IllegalStateException: id is already set,"
          + " the second value tested on the same instance"));
      return;
    }
    Assert.fail("SetterTester did not call setId(..) a second time on the same instance");
  }

  @Test
  public void aSetterThatIgnoresASecondCallFails() {
    try {
      new SetterTester().run(getPojoClass(CalledTwice.SetterIgnoringASecondCall.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Setter test failed, non equal value for field="));
      assertThat(expected.getMessage(), containsString("]], the second value tested on the same instance"));
      return;
    }
    Assert.fail("SetterTester did not call setId(..) a second time on the same instance");
  }

  @Test
  public void aGetterThatCachesAViewOfItsFieldFails() {
    try {
      new GetterTester().run(getPojoClass(CalledTwice.GetterCachingAView.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Getter returned non equal value for field="));
      assertThat(expected.getMessage(), containsString("]], the second value tested on the same instance"));
      return;
    }
    Assert.fail("GetterTester did not read getItems() a second time on the same instance");
  }

  @Test
  public void aFailureOnTheFirstValueDoesNotSayItWasTheSecond() {
    try {
      new SetterTester().run(getPojoClass(TwoConstantEnums.EmptySetter.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Setter test failed, non equal value for field="));
      assertThat(expected.getMessage(), not(containsString("the second value")));
      return;
    }
    Assert.fail("SetterTester passed a setter that stores nothing");
  }

  @Test
  public void aWitherFailingOnItsSecondValueSaysSo() {
    try {
      ValidatorBuilder.create().with(new SetterTester()).withSetterPrefix("with").build()
          .validate(getPojoClass(CalledTwice.WitherReturningItsFirstCopy.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Wither test failed, non equal value on the instance it"
          + " returned for field="));
      assertThat(expected.getMessage(), containsString("]], the second value tested on the same instance"));
      return;
    }
    Assert.fail("SetterTester did not call withName(..) a second time on the same instance");
  }

  @Test
  public void correctAccessorsPassOnEverySeed() {
    assertPassesOnEverySeed(Booleans.Correct.class, BoxedBooleans.Correct.class, TwoConstantEnums.Correct.class);
  }

  @Test
  public void correctWithersPassOnEverySeed() {
    assertPassesOnEverySeed(Booleans.CorrectWither.class, BoxedBooleans.CorrectWither.class,
        TwoConstantEnums.CorrectWither.class);
  }

  @Test
  public void correctAccessorsOfATypeWithOneValuePassOnEverySeed() {
    assertPassesOnEverySeed(OneValue.Correct.class, OneValue.CorrectFinal.class, OneValue.RefusingNull.class);
  }

  @Test
  public void aFinalFieldNoOtherValueCanBeBuiltOfIsTestedWithTheOneAfterTwentyMoreInstances() {
    AFinalFieldThatStopsVarying.startVarying();

    new GetterTester().run(getPojoClass(AFinalFieldThatStopsVarying.class));

    assertThat(AFinalFieldThatStopsVarying.countInstancesBuiltSinceTheGetterRan(), is(20));
  }

  @Test
  public void aFinalFieldWhoseArgumentHasNoOtherValueIsTestedWithTheOneAndNoInstanceIsBuilt() {
    AFinalFieldOfATypeThatStopsVarying.startVarying();

    new GetterTester().run(getPojoClass(AFinalFieldOfATypeThatStopsVarying.class));

    assertThat(AFinalFieldOfATypeThatStopsVarying.countTokensMadeSinceTheGetterRan(), is(20));
    assertThat(AFinalFieldOfATypeThatStopsVarying.countInstancesBuiltSinceTheGetterRan(), is(0));
  }

  @Test
  public void aFinalFieldWhoseConstructorRefusesAnotherValueIsTestedWithTheOne() {
    AFinalFieldWhoseConstructorRefusesAnotherValue.startAccepting();

    new GetterTester().run(getPojoClass(AFinalFieldWhoseConstructorRefusesAnotherValue.class));

    assertThat(AFinalFieldWhoseConstructorRefusesAnotherValue.countValuesRefused(), is(20));
  }

  @Test
  public void settersThatNormaliseTheirArgumentPassOnEverySeed() {
    assertPassesOnEverySeed(NormalisingSetters.class);
  }

  private static void assertFailsOnEverySeed(final Tester tester, final Class<?>... types) {
    for (final Class<?> type : types) {
      final List<Long> passing = new ArrayList<Long>();
      for (long seed = 0; seed < SEEDS; seed++)
        if (passes(type, seed, tester))
          passing.add(seed);
      assertThat(type.getName() + " passed " + tester.getClass().getSimpleName() + " on some seeds", passing,
          is(Collections.<Long>emptyList()));
    }
  }

  private static void assertPassesOnEverySeed(final Class<?>... types) {
    for (final Class<?> type : types) {
      final List<Long> failing = new ArrayList<Long>();
      for (long seed = 0; seed < SEEDS; seed++)
        if (!passes(type, seed, new GetterTester(), new SetterTester()))
          failing.add(seed);
      assertThat(type.getName() + " failed on some seeds", failing, is(Collections.<Long>emptyList()));
    }
  }

  private static boolean passes(final Class<?> type, final long seed, final Tester... testers) {
    try {
      ValidatorBuilder.create().with(testers).withSetterPrefix("with").withSeed(seed).build()
          .validate(getPojoClass(type));
      return true;
    } catch (AssertionError failure) {
      return false;
    }
  }
}
