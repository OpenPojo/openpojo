/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.random.generator.time;

import java.time.ZonedDateTime;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.random.generator.AbstractGeneratorTest;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.load.ClassUtil;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class ZonedDateTimeRandomGeneratorTest extends AbstractGeneratorTest {
  private static final String JAVA_TIME_ZONED_DATE_TIME = "java.time.ZonedDateTime";
  private PojoClass pojoClass;
  private RandomGenerator randomGenerator;

  @Before
  public void setup() {
    Assume.assumeTrue(ClassUtil.isClassLoaded(JAVA_TIME_ZONED_DATE_TIME));
    pojoClass = PojoClassFactory.getPojoClass(ZonedDateTimeRandomGenerator.class);
    randomGenerator = ZonedDateTimeRandomGenerator.getInstance();
  }

  protected PojoClass getPojoClass() {
    return pojoClass;
  }

  protected String getTypeName() {
    return JAVA_TIME_ZONED_DATE_TIME;
  }

  protected RandomGenerator getRandomGenerator() {
    return randomGenerator;
  }

  @Test
  public void theSeededSourceRepeatsTheValue() throws InterruptedException {
    RandomSource.reseed("a moment");
    Object first = randomGenerator.doGenerate(ZonedDateTime.class);
    Thread.sleep(2);
    RandomSource.reseed("a moment");

    Assert.assertEquals(first, randomGenerator.doGenerate(ZonedDateTime.class));
  }

  @Test
  public void valuesAreWithinAHundredYearsOfTheYear2000() {
    for (int count = 0; count < 100; count++) {
      int year = ((ZonedDateTime) randomGenerator.doGenerate(ZonedDateTime.class)).getYear();
      Assert.assertTrue("Year " + year + " is more than 100 years from 2000", year >= 1899 && year <= 2101);
    }
  }
}
