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
import java.util.Arrays;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.sampleclasses.normalising.AMagnitude;
import com.openpojo.validation.test.impl.sampleclasses.normalising.APercent;
import com.openpojo.validation.test.impl.sampleclasses.normalising.APeriod;
import com.openpojo.validation.test.impl.sampleclasses.normalising.ARange;
import com.openpojo.validation.test.impl.sampleclasses.normalising.AShortCode;
import com.openpojo.validation.test.impl.sampleclasses.normalising.AnInitial;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * A constructor that normalises its argument keeps it for some random values only, so GetterTester must judge a getter
 * by the field it reads, whatever argument the field was built from.
 */
public class GetterTesterNormalisingConstructorTest {
  private static final int SEEDS = 400;

  @Test
  public void aGetterOfAMinOrMaxOfTheArgumentsPassesOnEverySeed() {
    assertThat(seedsFailing(getPojoClass(ARange.class)), is(noSeeds()));
  }

  @Test
  public void aGetterOfAClampedArgumentPassesOnEverySeed() {
    assertThat(seedsFailing(getPojoClass(APercent.class)), is(noSeeds()));
  }

  @Test
  public void aGetterOfAnAbsoluteValuePassesOnEverySeed() {
    assertThat(seedsFailing(getPojoClass(AMagnitude.class)), is(noSeeds()));
  }

  @Test
  public void aGetterOfAnUpperCasedCharacterPassesOnEverySeed() {
    assertThat(seedsFailing(getPojoClass(AnInitial.class)), is(noSeeds()));
  }

  @Test
  public void aGetterOfATruncatedStringPassesOnEverySeed() {
    assertThat(seedsFailing(getPojoClass(AShortCode.class)), is(noSeeds()));
  }

  @Test
  public void gettersOfDatesSwappedIntoOrderPassOnEverySeed() {
    assertThat(seedsFailing(getPojoClass(APeriod.class)), is(noSeeds()));
  }

  public static List<Long> seedsFailing(final PojoClass pojoClass) {
    final List<Long> failing = new ArrayList<Long>();
    for (long seed = 0; seed < SEEDS; seed++) {
      try {
        ValidatorBuilder.create().with(new GetterTester()).withSeed(seed).build().validate(pojoClass);
      } catch (AssertionError failure) {
        failing.add(seed);
      }
    }
    return failing;
  }

  private static List<Long> noSeeds() {
    return Arrays.<Long>asList();
  }
}
