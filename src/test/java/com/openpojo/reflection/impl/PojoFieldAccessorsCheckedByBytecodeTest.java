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

package com.openpojo.reflection.impl;

import java.awt.image.BufferedImage;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.cache.PojoCache;
import com.openpojo.reflection.impl.sample.barename.notaccessors.ItemsWithASizeField;
import com.openpojo.reflection.impl.sample.bytecode.ConstantFields;
import com.openpojo.reflection.impl.sample.bytecode.GetSizeCountsAndSizeIsWrong;
import com.openpojo.reflection.impl.sample.bytecode.GetSizeOfAnotherTypeAndSizeIsWrong;
import com.openpojo.reflection.impl.sample.bytecode.IsOpenComputedAndOpenIsWrong;
import com.openpojo.reflection.impl.sample.bytecode.GetSizeCountsAndSizeReturnsTheField;
import com.openpojo.reflection.impl.sample.bytecode.ItemsWithAGetSize;
import com.openpojo.registry.ScopedConfiguration;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.sampleclasses.Bad_AGetterAndSetterClass;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

public class PojoFieldAccessorsCheckedByBytecodeTest {

  @Before
  @After
  public void cleanup() {
    PojoCache.clear();
  }

  @Test
  public void aGetXThatNeverReadsTheFieldIsItsGetterByDefault() {
    assertThat(field(ItemsWithAGetSize.class, "size").getGetter().getName(), is("getSize"));

    CommonCode.shouldFailTesterValidation(new GetterTester(), ItemsWithAGetSize.class);
  }

  @Test
  public void aGetXThatNeverReadsTheFieldIsNotItsGetterUnderTheBytecodeCheck() {
    assertThat(fieldCheckedByBytecode(ItemsWithAGetSize.class, "size").hasGetter(), is(false));

    ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(ItemsWithAGetSize.class));
    try {
      ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterMustExistRule()).build()
          .validate(PojoClassFactory.getPojoClass(ItemsWithAGetSize.class));
    } catch (AssertionError expected) {
      return;
    }
    throw new AssertionError("GetterMustExistRule passed a field whose only getter never reads it");
  }

  @Test
  public void underTheBytecodeCheckTheNextCandidateThatReadsTheFieldIsItsGetter() {
    assertThat(field(GetSizeCountsAndSizeReturnsTheField.class, "size").getGetter().getName(), is("getSize"));
    assertThat(fieldCheckedByBytecode(GetSizeCountsAndSizeReturnsTheField.class, "size").getGetter().getName(),
        is("size"));

    ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(GetSizeCountsAndSizeReturnsTheField.class));
  }

  @Test
  public void theGetterOfAFieldSetToAConstantIsItsGetterUnderTheBytecodeCheck() {
    assertThat(fieldCheckedByBytecode(ConstantFields.class, "kind").getGetter().getName(), is("getKind"));
    assertThat(fieldCheckedByBytecode(ConstantFields.class, "enabled").getGetter().getName(), is("isEnabled"));

    ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterMustExistRule())
        .with(new GetterTester()).build().validate(PojoClassFactory.getPojoClass(ConstantFields.class));
  }

  @Test
  public void aGetXPassedOverWarnsAndABareNamePassedOverLogsAtDebug() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(PojoMethodFactory.class);
    try {
      fieldCheckedByBytecode(ItemsWithAGetSize.class, "size");
      fieldCheckedByBytecode(ItemsWithASizeField.class, "size");

      List<LogEvent> events = spyAppender.getEventsForLogger(PojoMethodFactory.class);
      assertThat(priorityOf(events, "Getter=[getSize] in class=[" + ItemsWithAGetSize.class.getName()),
          is(LogEvent.Priority.WARN));
      assertThat(priorityOf(events, "Getter=[size] in class=[" + ItemsWithASizeField.class.getName()),
          is(LogEvent.Priority.DEBUG));
    } finally {
      spyAppender.stopCaptureForLogger(PojoMethodFactory.class);
    }
  }

  private static LogEvent.Priority priorityOf(List<LogEvent> events, String start) {
    for (LogEvent event : events)
      if (event.getMessage().startsWith(start))
        return event.getPriority();
    throw new AssertionError("No log event for " + start + " in " + events);
  }

  @Test
  public void aGetXThatFailsPointsToTheBytecodeCheck() {
    try {
      new GetterTester().run(PojoClassFactory.getPojoClass(ItemsWithAGetSize.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("If [getSize()] is not the getter of field [size], validate with"
          + " ValidatorBuilder.withAccessorsCheckedByBytecode()"));
      assertThat(failure.getMessage(), containsString("leaves the field without one, which only GetterMustExistRule"
          + " reports"));
      return;
    }
    Assert.fail(ItemsWithAGetSize.class + " passed GetterTester");
  }

  @Test
  public void underTheBytecodeCheckAFailingBareNameSaysTheGetXItHasNeverReadsTheField() {
    try {
      ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(GetSizeCountsAndSizeIsWrong.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("[getSize()] was passed over: it never reads the field"));
      assertThat(failure.getMessage(), not(containsString("add getSize()")));
      return;
    }
    Assert.fail(GetSizeCountsAndSizeIsWrong.class + " passed GetterTester");
  }

  @Test
  public void underTheBytecodeCheckAFailingBareNameNamesTheIsXItPassedOver() {
    try {
      ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(IsOpenComputedAndOpenIsWrong.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("[isOpen()] was passed over: it never reads the field"));
      return;
    }
    Assert.fail(IsOpenComputedAndOpenIsWrong.class + " passed GetterTester");
  }

  @Test
  public void underTheBytecodeCheckAGetXOfAnotherTypeIsNotSaidToNeverReadTheField() {
    try {
      ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(GetSizeOfAnotherTypeAndSizeIsWrong.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("[size()] is named after the field and reads it"));
      assertThat(failure.getMessage(), not(containsString("never reads the field")));
      return;
    }
    Assert.fail(GetSizeOfAnotherTypeAndSizeIsWrong.class + " passed GetterTester");
  }

  /**
   * OpenPojo in a class loader without ASM: a JDK class's bytecode is not read, so its getters need no ASM.
   */
  @Test
  public void theBytecodeOfAJdkClassIsNotRead() throws Exception {
    URL openPojo = PojoMethodFactory.class.getProtectionDomain().getCodeSource().getLocation();
    URLClassLoader withoutASM = new URLClassLoader(new URL[] { openPojo },
        ClassLoader.getSystemClassLoader().getParent());
    Thread thread = Thread.currentThread();
    ClassLoader contextClassLoader = thread.getContextClassLoader();
    thread.setContextClassLoader(withoutASM);
    try {
      Class<?> scopedConfiguration = withoutASM.loadClass(ScopedConfiguration.class.getName());
      Object checkedByBytecode = scopedConfiguration
          .getConstructor(Collection.class, Collection.class, Long.class, boolean.class)
          .newInstance(Collections.emptyList(), Collections.emptyList(), null, true);
      Object previous = scopedConfiguration.getMethod("enter").invoke(checkedByBytecode);
      try {
        Object pojoClass = withoutASM.loadClass(PojoClassFactory.class.getName())
            .getMethod("getPojoClass", Class.class).invoke(null, BufferedImage.class);
        Class<?> pojoField = withoutASM.loadClass(PojoField.class.getName());
        for (Object field : (List<?>) pojoClass.getClass().getMethod("getPojoFields").invoke(pojoClass))
          if ("colorModel".equals(pojoField.getMethod("getName").invoke(field))) {
            assertThat(pojoField.getMethod("hasGetter").invoke(field), is((Object) true));
            return;
          }
        Assert.fail("No field colorModel in " + BufferedImage.class);
      } finally {
        scopedConfiguration.getMethod("leave", scopedConfiguration).invoke(null, previous);
      }
    } finally {
      thread.setContextClassLoader(contextClassLoader);
      withoutASM.close();
    }
  }

  @Test
  public void underTheBytecodeCheckAFailingGetXHasNoHint() {
    try {
      ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(Bad_AGetterAndSetterClass.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), not(containsString("withAccessorsCheckedByBytecode")));
      return;
    }
    Assert.fail(Bad_AGetterAndSetterClass.class + " passed GetterTester");
  }

  static PojoField fieldCheckedByBytecode(Class<?> clazz, String fieldName) {
    ScopedConfiguration previous = new ScopedConfiguration(Collections.<RandomGenerator>emptyList(),
        Collections.<String>emptyList(), null, true).enter();
    try {
      return field(clazz, fieldName);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  static PojoField field(Class<?> clazz, String fieldName) {
    for (PojoField pojoField : PojoClassFactory.getPojoClass(clazz).getPojoFields())
      if (pojoField.getName().equals(fieldName))
        return pojoField;
    throw new AssertionError("No field " + fieldName + " in " + clazz);
  }
}
