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

import java.util.Arrays;
import java.util.TimeZone;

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
public class TimeZoneRandomGeneratorTest extends AbstractGeneratorTest {
  private static final String JAVA_UTIL_TIMEZONE = "java.util.TimeZone";
  private PojoClass pojoClass;
  private TimeZoneRandomGenerator randomGenerator;

  @Before
  public void setup() {
    Assume.assumeTrue(ClassUtil.isClassLoaded(JAVA_UTIL_TIMEZONE));
    pojoClass = PojoClassFactory.getPojoClass(TimeZoneRandomGenerator.class);
    randomGenerator = TimeZoneRandomGenerator.getInstance();
  }

  protected PojoClass getPojoClass() {
    return pojoClass;
  }

  protected String getTypeName() {
    return JAVA_UTIL_TIMEZONE;
  }

  protected RandomGenerator getRandomGenerator() {
    return randomGenerator;
  }

  @Test
  public void picksFromTheTimeZoneIdsInNameOrder() {
    String[] byName = TimeZone.getAvailableIDs();
    Arrays.sort(byName);
    for (int attempt = 0; attempt < 20; attempt++) {
      RandomSource.reseed("a time zone " + attempt);
      String expected = byName[RandomSource.getRandom().nextInt(byName.length)];
      RandomSource.reseed("a time zone " + attempt);

      Assert.assertEquals(expected, ((TimeZone) randomGenerator.doGenerate(TimeZone.class)).getID());
    }
  }
}
