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

package com.openpojo.reflection.internal.impl;

import java.time.LocalDate;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import org.junit.Assert;
import org.junit.Test;

/**
 * Strong encapsulation (JDK 16+): OpenPojo wraps a field it cannot open instead of failing, and says how to open it.
 */
public class PojoFieldImplAccessibilityTest {
  private static final String ADD_OPENS_JAVA_TIME = "--add-opens java.base/java.time=ALL-UNNAMED";

  @Test
  public void fieldOfAClassOnTheClassPathIsAccessible() {
    PojoField field = getField(PojoClassFactory.getPojoClass(SampleWithAField.class), "value");
    Assert.assertTrue(field.isAccessible());

    SampleWithAField instance = new SampleWithAField();
    field.set(instance, "written");
    Assert.assertEquals("written", field.get(instance));
  }

  @Test
  public void fieldInAPackageTheJdkDoesNotOpenIsInaccessibleFromJdk16() {
    PojoField year = getField(PojoClassFactory.getPojoClass(LocalDate.class), "year");
    LocalDate date = LocalDate.of(2026, 12, 8);

    if (JavaRuntime.featureVersion() < 16) {
      Assert.assertTrue(year.isAccessible());
      Assert.assertEquals(2026, year.get(date));
      return;
    }

    Assert.assertFalse(year.isAccessible());
    try {
      year.get(date);
      Assert.fail("Expected a ReflectionException reading an inaccessible field");
    } catch (ReflectionException e) {
      Assert.assertTrue(e.getMessage(), e.getMessage().contains(ADD_OPENS_JAVA_TIME));
    }
    try {
      year.set(date, 1999);
      Assert.fail("Expected a ReflectionException writing an inaccessible field");
    } catch (ReflectionException e) {
      Assert.assertTrue(e.getMessage(), e.getMessage().contains(ADD_OPENS_JAVA_TIME));
    }
  }

  @Test
  public void writingAStaticFinalFieldExplainsWhy() {
    PojoField constant = getField(PojoClassFactory.getPojoClass(SampleWithAField.class), "CONSTANT");
    try {
      constant.set(null, "changed");
      Assert.fail("Expected a ReflectionException writing a static final field");
    } catch (ReflectionException e) {
      Assert.assertTrue(e.getMessage(), e.getMessage().contains("static final"));
    }
  }

  @Test
  public void writingAFinalInstanceFieldWorksOrNamesTheFlagThatAllowsIt() {
    PojoField finalField = getField(PojoClassFactory.getPojoClass(SampleWithAField.class), "finalValue");
    SampleWithAField instance = new SampleWithAField();
    try {
      finalField.set(instance, "changed");
      Assert.assertEquals("changed", finalField.get(instance));
    } catch (ReflectionException e) {
      // Only when the JVM runs with --illegal-final-field-mutation=deny (JDK 26+).
      Assert.assertTrue(e.getMessage(), e.getMessage().contains("--enable-final-field-mutation=ALL-UNNAMED"));
    }
  }

  private static PojoField getField(PojoClass pojoClass, String name) {
    for (PojoField field : pojoClass.getPojoFields())
      if (field.getName().equals(name))
        return field;
    throw new AssertionError("No field [" + name + "] in " + pojoClass);
  }

  @SuppressWarnings("unused")
  private static class SampleWithAField {
    private static final String CONSTANT = "constant";
    private final String finalValue = new String("initial");
    private String value;
  }
}
