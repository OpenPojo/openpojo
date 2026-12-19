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

package com.openpojo.validation.violations;

import java.util.Arrays;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.DefaultValuesNullTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.ToStringTester;
import com.openpojo.validation.violations.sample.AConstructorThatThrows;
import com.openpojo.validation.violations.sample.ASetterThatThrows;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * An exception thrown by the class under test is reported with the member that threw it and what it threw.
 */
public class FailureMessagesTest {
  private static final String SETTER = "[public void " + ASetterThatThrows.class.getName()
      + ".setA(java.lang.String)] threw java.lang.IllegalArgumentException: a must be empty";
  private static final String CONSTRUCTOR = "[public " + AConstructorThatThrows.class.getName()
      + "(java.lang.String)] threw java.lang.IllegalStateException: ctor boom";

  @Test
  public void aSetterThatThrowsIsReportedWithTheSetterAndWhatItThrew() {
    try {
      new SetterTester().run(PojoClassFactory.getPojoClass(ASetterThatThrows.class));
      Assert.fail("The setter should have failed");
    } catch (RuntimeException failure) {
      assertThat(failure.getMessage(), containsString(SETTER));
    }
  }

  @Test
  public void aCollectedReportNamesTheSetterAndWhatItThrew() {
    Validator validator = ValidatorBuilder.create().with(new SetterTester(), testerFailingWith("another")).build();

    String report = failureOf(validator, ASetterThatThrows.class).getMessage();

    assertThat(report, startsWith("2 violations in 1 class:"));
    assertThat(report, containsString(SETTER));
  }

  @Test
  public void aConstructorThatThrowsIsReportedWithTheConstructorAndWhatItThrewByEveryTester() {
    for (Tester tester : Arrays.asList(new GetterTester(), new SetterTester(), new DefaultValuesNullTester(),
        new ToStringTester())) {
      try {
        tester.run(PojoClassFactory.getPojoClass(AConstructorThatThrows.class));
        Assert.fail(tester + " should have failed");
      } catch (RuntimeException failure) {
        assertThat(tester.toString(), failure.getMessage(), containsString(CONSTRUCTOR));
      }
    }
  }

  private static Tester testerFailingWith(final String message) {
    return new Tester() {
      public void run(PojoClass pojoClass) {
        Assert.fail(message);
      }
    };
  }

  private static AssertionError failureOf(Validator validator, Class<?> clazz) {
    try {
      validator.validate(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError failure) {
      return failure;
    }
    throw new AssertionError("Validation of " + clazz.getName() + " should have failed");
  }
}
