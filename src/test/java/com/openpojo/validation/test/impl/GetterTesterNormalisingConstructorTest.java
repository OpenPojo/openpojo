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

import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.sampleclasses.normalising.ACappedCount;
import com.openpojo.validation.test.impl.sampleclasses.normalising.AMagnitude;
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
    assertPassesOnEverySeed(ARange.class);
  }

  @Test
  public void aGetterOfAClampedArgumentPassesOnEverySeed() {
    assertPassesOnEverySeed(ACappedCount.class);
  }

  @Test
  public void aGetterOfAnAbsoluteValuePassesOnEverySeed() {
    assertPassesOnEverySeed(AMagnitude.class);
  }

  @Test
  public void aGetterOfAnUpperCasedCharacterPassesOnEverySeed() {
    assertPassesOnEverySeed(AnInitial.class);
  }

  @Test
  public void aGetterOfATruncatedStringPassesOnEverySeed() {
    assertPassesOnEverySeed(AShortCode.class);
  }

  @Test
  public void gettersOfDatesSwappedIntoOrderPassOnEverySeed() {
    assertPassesOnEverySeed(APeriod.class);
  }

  public static void assertPassesOnEverySeed(final Class<?> type) {
    assertThat(seedsFailing(getPojoClass(type)), is(Collections.<Long>emptyList()));
  }

  private static List<Long> seedsFailing(final PojoClass pojoClass) {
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
}
