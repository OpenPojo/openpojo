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

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
public class ZoneIdRandomGeneratorTest extends AbstractGeneratorTest {
  private static final String JAVA_TIME_ZONE_ID = "java.time.ZoneId";
  private PojoClass pojoClass;

  @Before
  public void setup() {
    Assume.assumeTrue(ClassUtil.isClassLoaded(JAVA_TIME_ZONE_ID));
    pojoClass = PojoClassFactory.getPojoClass(ZoneIdRandomGenerator.class);
  }

  protected PojoClass getPojoClass() {
    return pojoClass;
  }

  protected String getTypeName() {
    return JAVA_TIME_ZONE_ID;
  }

  protected RandomGenerator getRandomGenerator() {
    return ZoneIdRandomGenerator.getInstance();
  }

  @Test
  public void picksFromTheZoneIdsInNameOrder() {
    List<String> byName = new ArrayList<String>(ZoneId.getAvailableZoneIds());
    Collections.sort(byName);
    for (int attempt = 0; attempt < 20; attempt++) {
      RandomSource.reseed("a zone " + attempt);
      String expected = byName.get(RandomSource.getRandom().nextInt(byName.size()));
      RandomSource.reseed("a zone " + attempt);

      Assert.assertEquals(ZoneId.of(expected), ZoneIdRandomGenerator.getInstance().doGenerate(ZoneId.class));
    }
  }
}
