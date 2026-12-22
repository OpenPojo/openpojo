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

import javax.xml.datatype.XMLGregorianCalendar;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.generator.AbstractGeneratorTest;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class XMLGregorianCalendarTest extends AbstractGeneratorTest {
  protected PojoClass getPojoClass() {
    return PojoClassFactory.getPojoClass(XMLGregorianCalendarRandomGenerator.class);
  }

  protected String getTypeName() {
    return XMLGregorianCalendar.class.getName();
  }

  protected RandomGenerator getRandomGenerator() {
    return XMLGregorianCalendarRandomGenerator.getInstance();
  }

  @Test
  public void shouldAlwaysGenerateValidXMLGregorianCalendarValues() {
    RandomGenerator generator = getRandomGenerator();
    for (int i = 0; i < 50_000; i++) {
      XMLGregorianCalendar value = (XMLGregorianCalendar) generator.doGenerate(XMLGregorianCalendar.class);
      value.hashCode();
      Assert.assertTrue(value.equals(value.clone()));
    }
  }
}
