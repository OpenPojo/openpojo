/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.cache.PojoCache;
import com.openpojo.reflection.internal.impl.sample.lombok.BothNamingConventions;
import com.openpojo.reflection.internal.impl.sample.lombok.LombokStyleAccessors;
import com.openpojo.reflection.internal.impl.sample.lombok.PrefixedLombokStyleAccessors;
import com.openpojo.reflection.internal.impl.sample.lombok.WrongTypedJavaBeansGetterAndLombokGetter;
import com.openpojo.reflection.internal.impl.sample.lombok.broken.LombokGetterOfAnotherType;
import com.openpojo.reflection.internal.impl.sample.lombok.broken.LombokGetterReturnsWrongValue;
import com.openpojo.reflection.internal.impl.sample.lombok.broken.LombokSetterIgnoresValue;
import com.openpojo.reflection.utils.AttributeHelper;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * For a field whose second letter is upper case, such as aField, JavaBeans names the getter getaField and Lombok
 * names it getAField. The JavaBeans name is tried first, then Lombok's (#120).
 */
public class PojoFieldLombokAccessorNamesTest {

  @Before
  @After
  public void cleanup() {
    PojoCache.clear();
    AttributeHelper.clearRegistry();
  }

  @Test
  public void findsLombokStyleAccessors() {
    PojoField aField = field(LombokStyleAccessors.class, "aField");

    assertThat(aField.getGetter().getName(), is("getAField"));
    assertThat(aField.getSetter().getName(), is("setAField"));
  }

  @Test
  public void findsLombokStyleAccessorsOfABoolean() {
    PojoField aFlag = field(LombokStyleAccessors.class, "aFlag");

    assertThat(aFlag.getGetter().getName(), is("isAFlag"));
    assertThat(aFlag.getSetter().getName(), is("setAFlag"));
  }

  @Test
  public void findsLombokStyleAccessorsOfABooleanObject() {
    PojoField bFlag = field(LombokStyleAccessors.class, "bFlag");

    assertThat(bFlag.getGetter().getName(), is("getBFlag"));
    assertThat(bFlag.getSetter().getName(), is("setBFlag"));
  }

  @Test
  public void prefersTheJavaBeansNameWhenBothExist() {
    PojoField aField = field(BothNamingConventions.class, "aField");

    assertThat(aField.getGetter().getName(), is("getaField"));
    assertThat(aField.getSetter().getName(), is("setaField"));
  }

  @Test
  public void passesOverAJavaBeansGetterOfAnotherTypeToTheLombokOne() {
    PojoField aField = field(WrongTypedJavaBeansGetterAndLombokGetter.class, "aField");

    assertThat(aField.getGetter().getName(), is("getAField"));
  }

  @Test
  public void findsLombokStyleAccessorsOfAPrefixedField() {
    AttributeHelper.registerFieldPrefix("m");
    PojoField xValue = field(PrefixedLombokStyleAccessors.class, "mxValue");

    assertThat(xValue.getGetter().getName(), is("getXValue"));
    assertThat(xValue.getSetter().getName(), is("setXValue"));
  }

  @Test
  public void aLombokStyleClassPassesTheAccessorRulesAndTesters() {
    ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .build()
        .validate(PojoClassFactory.getPojoClass(LombokStyleAccessors.class));
  }

  @Test
  public void aClassWithBothNamesPassesTheTestersOnItsJavaBeansAccessors() {
    ValidatorBuilder.create()
        .with(new GetterTester(), new SetterTester())
        .build()
        .validate(PojoClassFactory.getPojoClass(BothNamingConventions.class));
  }

  @Test
  public void aLombokStyleGetterThatDoesNotReturnTheFieldFailsTheGetterTester() {
    CommonCode.shouldFailTesterValidation(new GetterTester(), LombokGetterReturnsWrongValue.class);
  }

  @Test
  public void aLombokStyleSetterThatDoesNotStoreTheValueFailsTheSetterTester() {
    CommonCode.shouldFailTesterValidation(new SetterTester(), LombokSetterIgnoresValue.class);
  }

  @Test
  public void aLombokStyleGetterOfAnotherTypeIsRejectedWithAWarning() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(PojoMethodFactory.class);
    try {
      assertThat(field(LombokGetterOfAnotherType.class, "aField").hasGetter(), is(false));

      List<LogEvent> events = spyAppender.getEventsForLogger(PojoMethodFactory.class);
      assertThat(priorityOfRejection(events, "Getter=[getAField]"), is(LogEvent.Priority.WARN));
    } finally {
      spyAppender.stopCaptureForLogger(PojoMethodFactory.class);
      LoggerFactory.autoDetect();
    }
  }

  private static LogEvent.Priority priorityOfRejection(List<LogEvent> events, String getter) {
    for (LogEvent event : events)
      if (event.getMessage().startsWith(getter))
        return event.getPriority();
    throw new AssertionError("No log event for " + getter + " in " + events);
  }

  private static PojoField field(Class<?> clazz, String fieldName) {
    for (PojoField pojoField : PojoClassFactory.getPojoClass(clazz).getPojoFields())
      if (pojoField.getName().equals(fieldName))
        return pojoField;
    throw new AssertionError("No field " + fieldName + " in " + clazz);
  }
}
