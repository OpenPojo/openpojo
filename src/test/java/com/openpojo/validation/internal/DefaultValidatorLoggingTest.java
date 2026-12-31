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

package com.openpojo.validation.internal;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.NoInaccessibleFieldsRule;
import com.openpojo.validation.test.Tester;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;

/**
 * What a run leaves out is logged as a warning, besides being listed as skipped when the run fails. A field out of
 * reach is logged as a warning too, and is not listed: nothing is left out for it.
 */
public class DefaultValidatorLoggingTest {
  private static final String PACKAGE_INFO_ONLY = "com.openpojo.validation.internal.packageinfoonly";
  private final SpyAppender spyAppender = new SpyAppender();

  @Before
  public void captureTheValidatorsLog() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    spyAppender.startCaptureForLogger(DefaultValidator.class);
  }

  @After
  public void releaseTheValidatorsLog() {
    spyAppender.stopCaptureForLogger(DefaultValidator.class);
    LoggerFactory.autoDetect();
  }

  @Test
  public void aSyntheticClassIsLoggedAsIgnored() {
    PojoClass packageInfo = PojoClassFactory.getPojoClasses(PACKAGE_INFO_ONLY).get(0);

    new DefaultValidator(rules(), noTesters()).validate(Arrays.asList(packageInfo, aClass()));

    LogEvent warning = theOnlyEvent();
    Assert.assertEquals(LogEvent.Priority.WARN, warning.getPriority());
    assertThat(warning.getMessage(), containsString("Attempt to validate synthetic class=["));
    assertThat(warning.getMessage(), containsString(PACKAGE_INFO_ONLY + ".package-info"));
  }

  @Test
  public void anInaccessibleFieldIsLoggedAsOutOfReachAndNotAsSkipped() {
    new DefaultValidator(rules(), noTesters()).validate(withAnInaccessibleField(AClassWithAField.class));

    LogEvent warning = theOnlyEvent();
    Assert.assertEquals(LogEvent.Priority.WARN, warning.getPriority());
    Assert.assertEquals(Accessibility.inaccessibleMessage(AClassWithAField.class.getName() + ".name",
        AClassWithAField.class), warning.getMessage());
  }

  @Test
  public void withNoInaccessibleFieldsRuleAnInaccessibleFieldFailsAndIsNotLogged() {
    List<Rule> theRule = Collections.<Rule>singletonList(new NoInaccessibleFieldsRule());
    try {
      new DefaultValidator(theRule, noTesters()).validate(withAnInaccessibleField(AClassWithAField.class));
    } catch (AssertionError expected) {
      Assert.assertEquals(Collections.<LogEvent>emptyList(), spyAppender.getEventsForLogger(DefaultValidator.class));
      return;
    }
    Assert.fail("NoInaccessibleFieldsRule passed a class with a field out of reach");
  }

  @Test
  public void testersOnAnInterfaceAreLoggedAsIgnored() {
    PojoClass anInterface = PojoClassFactory.getPojoClass(Tester.class);

    new DefaultValidator(new ArrayList<Rule>(), testers()).validate(Arrays.asList(anInterface, aClass()));

    LogEvent warning = theOnlyEvent();
    Assert.assertEquals(LogEvent.Priority.WARN, warning.getPriority());
    assertThat(warning.getMessage(),
        containsString("Attempt to execute behavioural test on non-constructable class=["));
    assertThat(warning.getMessage(), containsString(Tester.class.getName()));
  }

  @Test
  public void aRuleAloneOnAnInterfaceLogsNothing() {
    new DefaultValidator(rules(), noTesters()).validate(PojoClassFactory.getPojoClass(Tester.class));

    Assert.assertEquals(Collections.<LogEvent>emptyList(), spyAppender.getEventsForLogger(DefaultValidator.class));
  }

  private LogEvent theOnlyEvent() {
    List<LogEvent> events = spyAppender.getEventsForLogger(DefaultValidator.class);
    Assert.assertEquals(events.toString(), 1, events.size());
    return events.get(0);
  }

  private static PojoClass aClass() {
    return PojoClassFactory.getPojoClass(AClassWithAField.class);
  }

  private static List<Rule> rules() {
    return Collections.<Rule>singletonList(new Rule() {
      public void evaluate(PojoClass pojoClass) {
      }
    });
  }

  private static List<Tester> testers() {
    return Collections.<Tester>singletonList(new Tester() {
      public void run(PojoClass pojoClass) {
      }
    });
  }

  private static List<Tester> noTesters() {
    return new ArrayList<Tester>();
  }

  private static PojoClass withAnInaccessibleField(Class<?> clazz) {
    final PojoClass pojoClass = PojoClassFactory.getPojoClass(clazz);
    final PojoField field = pojoClass.getPojoFields().get(0);
    final PojoField inaccessible = (PojoField) Proxy.newProxyInstance(PojoField.class.getClassLoader(),
        new Class<?>[] { PojoField.class }, new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getName().equals("isAccessible"))
              return false;
            return method.invoke(field, args);
          }
        });
    return (PojoClass) Proxy.newProxyInstance(PojoClass.class.getClassLoader(), new Class<?>[] { PojoClass.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getName().equals("getPojoFields"))
              return Collections.singletonList(inaccessible);
            return method.invoke(pojoClass, args);
          }
        });
  }

  private static class AClassWithAField {
    @SuppressWarnings("unused")
    private String name;
  }
}
