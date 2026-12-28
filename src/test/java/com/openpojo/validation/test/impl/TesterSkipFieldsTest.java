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

import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.FinalFields_GetterReturnsWrongField;
import com.openpojo.validation.test.impl.sampleclasses.SkipFields_BrokenAccessors;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * GetterTester and SetterTester leave out the fields named in their constructor, as #66 asked and #90 first proposed.
 */
public class TesterSkipFieldsTest {

  @Test
  public void getterTesterShouldFailOnBrokenGetter() {
    CommonCode.shouldFailTesterValidation(new GetterTester(), SkipFields_BrokenAccessors.class);
  }

  @Test
  public void getterTesterShouldPassWhenBrokenFieldIsSkipped() {
    CommonCode.shouldPassTesterValidation(new GetterTester("broken"), SkipFields_BrokenAccessors.class);
  }

  @Test
  public void getterTesterShouldStillFailWhenAnotherFieldIsSkipped() {
    CommonCode.shouldFailTesterValidation(new GetterTester("name"), SkipFields_BrokenAccessors.class);
  }

  @Test
  public void getterTesterShouldSkipFinalFieldSetThroughConstructor() {
    new GetterTester("first").run(getPojoClass(FinalFields_GetterReturnsWrongField.class));
  }

  @Test
  public void setterTesterShouldFailOnBrokenSetter() {
    CommonCode.shouldFailTesterValidation(new SetterTester(), SkipFields_BrokenAccessors.class);
  }

  @Test
  public void setterTesterShouldPassWhenBrokenFieldIsSkipped() {
    CommonCode.shouldPassTesterValidation(new SetterTester("broken"), SkipFields_BrokenAccessors.class);
  }

  @Test
  public void setterTesterShouldStillFailWhenAnotherFieldIsSkipped() {
    CommonCode.shouldFailTesterValidation(new SetterTester("name"), SkipFields_BrokenAccessors.class);
  }

  @Test
  public void shouldLogSkippedFieldUnderTheTester() {
    assertSkipLoggedUnder(GetterTester.class, new GetterTester("broken"));
    assertSkipLoggedUnder(SetterTester.class, new SetterTester("broken"));
  }

  private static void assertSkipLoggedUnder(Class<?> testerClass, Tester tester) {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(testerClass);
    try {
      tester.run(getPojoClass(SkipFields_BrokenAccessors.class));
      List<LogEvent> events = spyAppender.getEventsForLogger(testerClass);
      boolean logged = false;
      for (LogEvent event : events)
        logged |= event.getMessage().contains("broken") && event.getMessage().contains("skip list");
      assertThat("skip of field broken logged under " + testerClass.getName() + " in " + events, logged, is(true));
    } finally {
      spyAppender.stopCaptureForLogger(testerClass);
      LoggerFactory.autoDetect();
    }
  }

  @Test
  public void shouldKeepNoArgumentConstructorsForCodeCompiledAgainstEarlierReleases() throws NoSuchMethodException {
    GetterTester.class.getConstructor();
    SetterTester.class.getConstructor();
  }
}
