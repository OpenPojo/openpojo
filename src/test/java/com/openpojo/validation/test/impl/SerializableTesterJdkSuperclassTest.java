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
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.ADateWithALabel;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.AListWithAName;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.ASerializableWithANullStatic;
import com.openpojo.validation.test.impl.sampleclasses.jdksuperclass.AnExceptionWithACode;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.nullValue;
import static org.junit.Assert.assertThat;

/**
 * A Serializable class with a JDK superclass passes on every JDK and without --add-opens: the tester fills the fields
 * the class and its own superclasses declare, and leaves the JDK superclass, which serializes its own state (#195).
 */
public class SerializableTesterJdkSuperclassTest {

  @Test
  public void aCustomExceptionPasses() {
    validate(AnExceptionWithACode.class);
  }

  @Test
  public void aSubclassOfArrayListPasses() {
    validate(AListWithAName.class);
  }

  @Test
  public void aSubclassOfDatePasses() {
    validate(ADateWithALabel.class);
  }

  @Test
  public void aNullStaticFieldIsLeftAlone() {
    ASerializableWithANullStatic.shared = null;
    validate(ASerializableWithANullStatic.class);
    assertThat(ASerializableWithANullStatic.shared, nullValue());
  }

  private static void validate(Class<?> clazz) {
    ValidatorBuilder.create().with(new SerializableTester()).build().validate(PojoClassFactory.getPojoClass(clazz));
  }
}
