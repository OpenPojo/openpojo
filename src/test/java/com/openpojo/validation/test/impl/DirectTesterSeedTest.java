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

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoDispatchingHashCodeAndEquals;
import com.openpojo.validation.test.impl.sampleclasses.DefaultValueNullClass;
import com.openpojo.validation.test.impl.sampleclasses.Good_AGetterAndSetterClass;
import com.openpojo.validation.test.impl.sampleclasses.SerializationTest_SimpleSerializable;
import com.openpojo.validation.test.impl.sampleclasses.ToStringTester_DispatchingToBusinessIdentity;
import com.openpojo.validation.test.impl.sampleclasses.equality.HandWrittenEquality;
import org.junit.Assert;
import org.junit.Test;

/**
 * A tester run directly, not through a validator, starts from its thread's seed and the name of the class it tests, as
 * each tester in a validator starts from the validator's, so a validator built with the seed its failure names
 * repeats its values whatever was drawn before it.
 */
public class DirectTesterSeedTest {

  @Test
  public void getterTesterRunDirectlyRepeatsItsValues() {
    PojoClass recording = PojoClassFactory.getPojoClass(Recording.class);
    new GetterTester().run(recording);
    Recording.values.clear();
    RandomFactory.getRandomValue(Long.class);
    new GetterTester().run(recording);
    List<String> first = new ArrayList<String>(Recording.values);

    Recording.values.clear();
    RandomFactory.getRandomValue(String.class);
    new GetterTester().run(recording);

    Assert.assertFalse(first.isEmpty());
    Assert.assertEquals(first, Recording.values);
  }

  @Test
  public void getterTesterRunDirectlyStartsFromTheSeed() {
    assertStartsFromTheSeed(new GetterTester(), Good_AGetterAndSetterClass.class);
  }

  @Test
  public void setterTesterRunDirectlyStartsFromTheSeed() {
    assertStartsFromTheSeed(new SetterTester(), Good_AGetterAndSetterClass.class);
  }

  @Test
  public void defaultValuesNullTesterRunDirectlyStartsFromTheSeed() {
    assertStartsFromTheSeed(new DefaultValuesNullTester(), DefaultValueNullClass.class);
  }

  @Test
  public void equalsAndHashCodeTesterRunDirectlyStartsFromTheSeed() {
    assertStartsFromTheSeed(new EqualsAndHashCodeTester(), HandWrittenEquality.class);
  }

  @Test
  public void businessIdentityTesterRunDirectlyStartsFromTheSeed() {
    assertStartsFromTheSeed(new BusinessIdentityTester(), ABusinessPojoDispatchingHashCodeAndEquals.class);
  }

  @Test
  public void toStringTesterRunDirectlyStartsFromTheSeed() {
    assertStartsFromTheSeed(new ToStringTester(), ToStringTester_DispatchingToBusinessIdentity.class);
  }

  @Test
  public void serializableTesterRunDirectlyStartsFromTheSeed() {
    assertStartsFromTheSeed(new SerializableTester(), SerializationTest_SimpleSerializable.class);
  }

  @Test
  public void everyTesterOpenPojoShipsStartsFromTheSeedWhenRunDirectly() throws Exception {
    List<PojoClass> testers = PojoClassFactory.enumerateClassesByExtendingType(Tester.class.getPackage().getName()
        + ".impl", Tester.class, new PojoClassFilter() {
      public boolean include(PojoClass pojoClass) {
        Class<?> clazz = pojoClass.getClazz();
        return clazz.getPackage().getName().equals(GetterTester.class.getPackage().getName())
            && !clazz.getName().contains("$") && !Modifier.isAbstract(clazz.getModifiers())
            && clazz.getProtectionDomain().getCodeSource().equals(GetterTester.class.getProtectionDomain()
            .getCodeSource());
      }
    });
    Assert.assertEquals("Every tester OpenPojo ships, found: " + testers, 7, testers.size());

    PojoClass pojoClass = PojoClassFactory.getPojoClass(Good_AGetterAndSetterClass.class);
    for (PojoClass testerClass : testers) {
      Tester tester = (Tester) testerClass.getClazz().getConstructor().newInstance();
      nextDrawAfterAnyFailure(tester, pojoClass);

      long first = nextDrawAfterAnyFailure(tester, pojoClass);
      RandomFactory.getRandomValue(String.class);
      long second = nextDrawAfterAnyFailure(tester, pojoClass);

      Assert.assertEquals(testerClass.getName() + " should start from the seed", first, second);
    }
  }

  @Test
  public void aTesterInAValidatorWithTheSeedItNamesDrawsWhatItDrawsRunDirectly() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Good_AGetterAndSetterClass.class);
    nextDrawAfter(new GetterTester(), pojoClass);
    long direct = nextDrawAfter(new GetterTester(), pojoClass);
    final long[] inAValidator = new long[1];

    ValidatorBuilder.create().with(new SetterTester(), new Tester() {
      public void run(PojoClass tested) {
        inAValidator[0] = nextDrawAfter(new GetterTester(), tested);
      }
    }).withSeed(RandomSource.getSeed()).build().validate(pojoClass);

    Assert.assertEquals(direct, inAValidator[0]);
  }

  @Test
  public void aTesterOfYourOwnInAValidatorStartsFromTheSeedWhateverRanBeforeIt() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Good_AGetterAndSetterClass.class);
    final List<Long> drawn = new ArrayList<Long>();
    Tester drawsOnce = new Tester() {
      public void run(PojoClass tested) {
        drawn.add(RandomSource.getRandom().nextLong());
      }
    };

    ValidatorBuilder.create().with(drawsOnce).withSeed(42).build().validate(pojoClass);
    ValidatorBuilder.create().with(new SetterTester(), drawsOnce).withSeed(42).build().validate(pojoClass);

    Assert.assertEquals(2, drawn.size());
    Assert.assertEquals(drawn.get(0), drawn.get(1));
  }

  /**
   * What a tester draws depends only on where the thread's source starts, so the next draw after two runs, each after
   * different draws, is the same only when the tester restarts the source. The first run is not compared, since what a
   * class caches on its first use may draw values once per JVM.
   */
  private static void assertStartsFromTheSeed(Tester tester, Class<?> clazz) {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);
    nextDrawAfter(tester, pojoClass);

    long first = nextDrawAfter(tester, pojoClass);
    RandomFactory.getRandomValue(String.class);
    long second = nextDrawAfter(tester, pojoClass);

    Assert.assertEquals(tester.getClass().getSimpleName() + " should start from the seed", first, second);
  }

  private static long nextDrawAfter(Tester tester, PojoClass pojoClass) {
    tester.run(pojoClass);
    return RandomSource.getRandom().nextLong();
  }

  /**
   * A tester that fails on the class draws the same values up to its failure, so the next draw still shows where it
   * started.
   */
  private static long nextDrawAfterAnyFailure(Tester tester, PojoClass pojoClass) {
    try {
      tester.run(pojoClass);
    } catch (AssertionError | RuntimeException failure) {
      LoggerFactory.getLogger(DirectTesterSeedTest.class).debug("{0} failed on {1}: {2}", tester, pojoClass, failure);
    }
    return RandomSource.getRandom().nextLong();
  }

  public static class Recording {
    private static final List<String> values = new ArrayList<String>();
    private String name;
    private String nickName;

    public String getName() {
      values.add(name);
      return name;
    }

    public String getNickName() {
      values.add(nickName);
      return nickName;
    }
  }
}
