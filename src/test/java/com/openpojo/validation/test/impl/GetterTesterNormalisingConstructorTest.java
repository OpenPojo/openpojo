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
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.internal.construct.ConstructorBinder;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.normalising.ACappedCount;
import com.openpojo.validation.test.impl.sampleclasses.normalising.AMagnitude;
import com.openpojo.validation.test.impl.sampleclasses.normalising.APeriod;
import com.openpojo.validation.test.impl.sampleclasses.normalising.ARange;
import com.openpojo.validation.test.impl.sampleclasses.normalising.AShortCode;
import com.openpojo.validation.test.impl.sampleclasses.normalising.AnInitial;
import com.openpojo.validation.utils.ValidationHelper;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.junit.Assert.assertThat;

/**
 * A constructor that normalises its argument keeps it for some random values only, so GetterTester must judge a getter
 * by the field it reads, whatever argument the field was built from.
 */
public class GetterTesterNormalisingConstructorTest {
  private static final int SEEDS = 400;

  @Test
  public void aGetterOfAMinOrMaxOfTheArgumentsPassesOnEverySeed() {
    assertPassesOnEverySeed(ARange.class, "lo");
  }

  @Test
  public void aGetterOfAClampedArgumentPassesOnEverySeed() {
    assertPassesOnEverySeed(ACappedCount.class, "count");
  }

  @Test
  public void aGetterOfAnAbsoluteValuePassesOnEverySeed() {
    assertPassesOnEverySeed(AMagnitude.class, "magnitude");
  }

  @Test
  public void aGetterOfAnUpperCasedCharacterPassesOnEverySeed() {
    assertPassesOnEverySeed(AnInitial.class, "initial");
  }

  @Test
  public void aGetterOfATruncatedStringPassesOnEverySeed() {
    assertPassesOnEverySeed(AShortCode.class, "code");
  }

  @Test
  public void gettersOfDatesSwappedIntoOrderPassOnEverySeed() {
    assertPassesOnEverySeed(APeriod.class, "start");
  }

  /**
   * The field must also be bound to its argument on some of the same seeds, or the getter is only ever tested on an
   * instance and the case proves nothing about the constructor path.
   */
  public static void assertPassesOnEverySeed(final Class<?> type, final String fieldName) {
    final PojoClass pojoClass = getPojoClass(type);
    PojoField field = null;
    for (final PojoField candidate : pojoClass.getPojoFields())
      if (candidate.getName().equals(fieldName))
        field = candidate;
    assertThat("no field [" + fieldName + "] in " + type, field, notNullValue());

    assertThat(seedsFailing(pojoClass), is(Collections.<Long>emptyList()));
    assertThat("[" + fieldName + "] was not bound to a constructor argument on any seed",
        seedsBinding(field, pojoClass), is(not(Collections.<Long>emptyList())));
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

  private static List<Long> seedsBinding(final PojoField field, final PojoClass pojoClass) {
    final List<Long> binding = new ArrayList<Long>();
    for (long seed = 0; seed < SEEDS; seed++) {
      final BindingProbe probe = new BindingProbe(field);
      ValidatorBuilder.create().with(probe).withSeed(seed).build().validate(pojoClass);
      if (probe.bound)
        binding.add(seed);
    }
    return binding;
  }

  /**
   * Draws what GetterTester draws before it binds, a basic instance and then the bindings, so a seed binds here exactly
   * when it binds there.
   */
  private static final class BindingProbe implements Tester {
    private final PojoField field;
    private boolean bound;

    private BindingProbe(final PojoField field) {
      this.field = field;
    }

    public void run(final PojoClass pojoClass) {
      ValidationHelper.getBasicInstance(pojoClass);
      bound = ConstructorBinder.bindFinalFields(pojoClass).get(field) != null;
    }
  }
}
