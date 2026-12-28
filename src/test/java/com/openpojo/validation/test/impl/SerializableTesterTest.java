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

package com.openpojo.validation.test.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.FinalFields_SerializableWhoseFullConstructorThrows;
import com.openpojo.validation.test.impl.sampleclasses.SerializableTest_NonSerializableClass;
import com.openpojo.validation.test.impl.sampleclasses.SerializableTest_SerializableChildForSerializableParentWithNonSerializableFieldClass;
import com.openpojo.validation.test.impl.sampleclasses.SerializableTest_SerializableWithNonSerializableField;
import com.openpojo.validation.test.impl.sampleclasses.SerializableTest_SerializableWithTransientNonSerializableField;
import com.openpojo.validation.test.impl.sampleclasses.SerializableTest_WithNullStaticFields;
import com.openpojo.validation.test.impl.sampleclasses.SerializationTest_SimpleSerializable;
import com.openpojo.validation.test.impl.sampleclasses.SerializerTest_SerializableThatThrowsExceptionOnReadObject;
import com.openpojo.validation.test.impl.sampleclasses.SerializerTest_SerializableThatThrowsExceptionOnWriteObject;
import com.openpojo.validation.utils.sample.ASerializableOwner;
import com.openpojo.validation.utils.sample.AnAbstractPerson;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * @author oshoukry
 */
public class SerializableTesterTest {

  private SpyAppender spyAppender;
  private Class<? extends Tester> testerClass;
  private SerializableTester serializableTester;

  @Rule
  public ExpectedException expectedException = ExpectedException.none();

  @Before
  public void setUp() throws Exception {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    testerClass = SerializableTester.class;
    serializableTester = new SerializableTester();

    spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(testerClass);
  }

  @After
  public void tearDown() {
    spyAppender.stopCaptureForLogger(testerClass);
    LoggerFactory.autoDetect();
  }

  @Test
  public void shouldSkipOverNonSerializableClass() {
    final Class<?> nonSerializableClassClass = SerializableTest_NonSerializableClass.class;
    CommonCode.shouldPassTesterValidation(serializableTester, nonSerializableClassClass);

    final List<LogEvent> eventsForLogger = spyAppender.getEventsForLogger(testerClass);

    assertThat(eventsForLogger.size(), is(1));
    assertThat(eventsForLogger.get(0).getMessage(),
        is("Class [" + nonSerializableClassClass + "] is not serializable, skipping validation"));
  }

  @Test
  public void shouldWarnAndPassWhenTheMostCompleteConstructorFailsForAnotherReasonThanASM() {
    final Class<?> clazz = FinalFields_SerializableWhoseFullConstructorThrows.class;
    CommonCode.shouldPassTesterValidation(serializableTester, clazz);

    int warnings = 0;
    for (LogEvent event : spyAppender.getEventsForLogger(testerClass)) {
      if (event.getMessage().startsWith("Could not construct [" + clazz + "] with its most complete constructor"))
        warnings++;
    }
    assertThat(warnings, is(1));
  }

  @Test
  public void shouldFailWhenTheMostCompleteConstructorFailsBecauseASMCouldNotOpenAClass() {
    final ASMReadException unreadable = ASMReadException.getInstance("Cannot open [class some.Kind] with ASM [9.0]");
    final Validator validator = ValidatorBuilder.create().with(serializableTester)
        .withRandomGenerator(new RandomGenerator() {
          public Collection<Class<?>> getTypes() {
            return Collections.<Class<?>>singletonList(AnAbstractPerson.class);
          }

          public Object doGenerate(Class<?> type) {
            throw unreadable;
          }
        }).build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(ASerializableOwner.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Testers could not run on [" + ASerializableOwner.class.getName()
          + "]. " + unreadable.getMessage()));
      return;
    }
    Assert.fail("A final field that was never filled passed the serialization check");
  }

  @Test
  public void shouldPassSerializationTest() {
    SerializationTest_SimpleSerializable simpleSerializable = new SerializationTest_SimpleSerializable();
    simpleSerializable.setName(RandomFactory.getRandomValue(String.class));

    PojoClass pojoClass = PojoClassFactory.getPojoClass(SerializationTest_SimpleSerializable.class);
    serializableTester.run(pojoClass);

  }

  @Test
  public void staticFieldsAreLeftAsTheyAreEvenInStrictMode() {
    SerializableTest_WithNullStaticFields.shared = null;
    SerializableTest_WithNullStaticFields.sharedTask = null;
    CommonCode.shouldPassTesterValidation(new SerializableTester(true), SerializableTest_WithNullStaticFields.class);
    Assert.assertNull(SerializableTest_WithNullStaticFields.shared);
    Assert.assertNull(SerializableTest_WithNullStaticFields.sharedTask);
  }

  @Test
  public void shouldFailNonSerializableObject() {
    Class clazz = SerializableTest_SerializableWithNonSerializableField.class;
    PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);

    expectedException.expect(AssertionError.class);
    expectedException.expectMessage(
        "Class ["
            + clazz.getName()
            + "] has non-serializable field type ["
            + pojoClass.getPojoFields().get(0)
            + "]"
    );

    serializableTester.run(pojoClass);
  }

  @Test
  public void shouldNotFailIfNonSerializableIsTransient() {
    Class clazz = SerializableTest_SerializableWithTransientNonSerializableField.class;
    PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);

    serializableTester.run(pojoClass);
  }

  @Test
  public void shouldFailOnObjectWrite() {
    Class clazz = SerializerTest_SerializableThatThrowsExceptionOnWriteObject.class;
    PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);

    expectedException.expect(AssertionError.class);
    expectedException.expectMessage("Failed to run " + serializableTester.getClass().getName()
        + " - Got exception [java.lang.RuntimeException: java.io.IOException: Can't write object]");
    serializableTester.run(pojoClass);
  }

  @Test
  public void shouldFailOnReadObject() {
    Class clazz = SerializerTest_SerializableThatThrowsExceptionOnReadObject.class;
    PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);

    expectedException.expect(AssertionError.class);
    expectedException.expectMessage("Failed to run " + serializableTester.getClass().getName()
        + " - Got exception [java.lang.RuntimeException: java.io.IOException: Can't read object]");
    serializableTester.run(pojoClass);
  }

  @Test
  public void shouldFailSerializingSerializableChildOfSerializableParentWithNonSerializableField() {
    Class clazz = SerializableTest_SerializableChildForSerializableParentWithNonSerializableFieldClass.class;
    PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);
    expectedException.expect(AssertionError.class);
    expectedException.expectMessage("Class [" + clazz.getName() + "] has non-serializable field type ["
        + SerializableTest_NonSerializableClass.class.getName() + "] which is inherited from a super class");

    serializableTester.run(pojoClass);
  }

}