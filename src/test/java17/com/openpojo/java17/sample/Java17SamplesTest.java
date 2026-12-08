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

package com.openpojo.java17.sample;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.Test;

/**
 * Guards the JDK 17+ samples: M4 relies on each one being exactly what its name says.
 */
public class Java17SamplesTest {

  @Test
  public void aRecordIsARecordWithTwoComponents() {
    Assert.assertTrue(ARecord.class.isRecord());
    Assert.assertEquals(2, ARecord.class.getRecordComponents().length);
  }

  @Test
  public void aSealedShapePermitsACircleAndASquare() {
    Assert.assertTrue(ASealedShape.class.isSealed());
    Assert.assertEquals(Arrays.asList(ACircle.class, ASquare.class),
        Arrays.asList(ASealedShape.class.getPermittedSubclasses()));
    Assert.assertTrue(ASquare.class.isRecord());
    Assert.assertFalse(ACircle.class.isRecord());
  }

  @Test
  public void definesAHiddenPojo() {
    Class<?> hidden = HiddenClasses.defineHiddenPojo();
    Assert.assertTrue(hidden.isHidden());
    Assert.assertNotEquals(AHiddenClassTemplate.class, hidden);
    Assert.assertEquals(2, hidden.getDeclaredMethods().length);
  }
}
