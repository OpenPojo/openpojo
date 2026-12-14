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

import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.AChildOfAnExceptionWithATask;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.ADateWithALabel;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.AListWithAName;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.ATimestampWithANote;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.AnExceptionWithACode;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.AnExceptionWithATask;
import org.junit.Test;

import static com.openpojo.validation.CommonCode.shouldPassTesterValidation;
import static org.hamcrest.CoreMatchers.containsString;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

/**
 * A Serializable class with a JDK superclass passes on every JDK and without --add-opens: the tester checks the fields
 * the class and its own superclasses declare, and leaves the JDK superclass, which serializes its own state (#195).
 */
public class SerializableTesterJdkSuperclassTest {

  @Test
  public void aCustomExceptionPasses() {
    shouldPassTesterValidation(new SerializableTester(), AnExceptionWithACode.class);
  }

  @Test
  public void aSubclassOfArrayListPasses() {
    shouldPassTesterValidation(new SerializableTester(), AListWithAName.class);
  }

  @Test
  public void aSubclassOfDatePasses() {
    shouldPassTesterValidation(new SerializableTester(), ADateWithALabel.class);
  }

  @Test
  public void aSubclassOfAClassThePlatformLoaderLoadsPasses() {
    shouldPassTesterValidation(new SerializableTester(), ATimestampWithANote.class);
  }

  @Test
  public void theFieldsOfTheClassItselfAreStillChecked() {
    assertStrictModeRefusesTheTaskField(AnExceptionWithATask.class);
  }

  @Test
  public void theFieldsOfASuperclassBelowTheJdkAreStillChecked() {
    assertStrictModeRefusesTheTaskField(AChildOfAnExceptionWithATask.class);
  }

  private static void assertStrictModeRefusesTheTaskField(Class<?> clazz) {
    try {
      new SerializableTester(true).run(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString(
          "Field [task] is an interface that allows non-Serializable types on a Serializable [" + clazz + "]"));
      return;
    }
    fail("strict SerializableTester passed [" + clazz + "], whose task field allows non-Serializable values");
  }
}
