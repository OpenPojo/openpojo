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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.DefaultValuesNullTester;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.ToStringTester;
import com.openpojo.validation.violations.sample.AConstructorThatThrows;
import com.openpojo.validation.violations.sample.AGoodPojo;
import com.openpojo.validation.violations.sample.ASecondConstructionThatRunsOutOfMemory;
import com.openpojo.validation.violations.sample.ASetterThatRunsOutOfMemory;
import com.openpojo.validation.violations.sample.ASetterThatThrows;
import com.openpojo.validation.violations.sample.ASetterThatThrowsAWrapper;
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
  public void aCollectedReportListsTheRootCauseOfWhatTheSetterThrewOnce() {
    Validator validator = ValidatorBuilder.create().with(new SetterTester(), testerFailingWith("another")).build();

    String report = failureOf(validator, ASetterThatThrowsAWrapper.class).getMessage();

    assertThat(report, containsString("[public void " + ASetterThatThrowsAWrapper.class.getName()
        + ".setA(java.lang.String)] threw java.lang.IllegalStateException: the wrapper, caused by"
        + " java.lang.IllegalArgumentException: the root\n"));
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

  @Test
  public void anOutOfMemoryErrorFromTheClassUnderTestStopsTheRun() {
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(new SetterTester(), recordingTester(ran))
        .build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(ASetterThatRunsOutOfMemory.class));
      Assert.fail("The error should have stopped validation");
    } catch (OutOfMemoryError failure) {
      Assert.assertSame(ASetterThatRunsOutOfMemory.FATAL, failure);
    }
    Assert.assertEquals(Collections.<String>emptyList(), ran);
  }

  @Test
  public void anOutOfMemoryErrorIsNotTakenForAFailureByATesterThatHandlesExceptions() {
    assertTheSecondConstructionStopsTheRun(false);
  }

  @Test
  public void anOutOfMemoryErrorTheMemberWrapsIsNotTakenForAFailureByATesterThatHandlesExceptions() {
    assertTheSecondConstructionStopsTheRun(true);
  }

  private static void assertTheSecondConstructionStopsTheRun(boolean wrapped) {
    ASecondConstructionThatRunsOutOfMemory.reset(wrapped);
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(new EqualsAndHashCodeTester(), recordingTester(ran))
        .build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(ASecondConstructionThatRunsOutOfMemory.class));
      Assert.fail("The error should have stopped validation");
    } catch (OutOfMemoryError failure) {
      Assert.assertSame(ASecondConstructionThatRunsOutOfMemory.FATAL, failure);
    } finally {
      ASecondConstructionThatRunsOutOfMemory.reset(false);
    }
    Assert.assertEquals(Collections.<String>emptyList(), ran);
  }

  @Test
  public void aWrappedVirtualMachineErrorStopsTheRun() {
    final InternalError fatal = new InternalError("pretend the JVM broke");
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(testerThrowing(new IllegalStateException("outer", new RuntimeException(fatal))), recordingTester(ran))
        .build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(AGoodPojo.class));
      Assert.fail("The error should have stopped validation");
    } catch (InternalError failure) {
      Assert.assertSame(fatal, failure);
    }
    Assert.assertEquals(Collections.<String>emptyList(), ran);
  }

  @Test
  public void aWrappedStackOverflowErrorIsReportedAndTheRunGoesOn() {
    final IllegalStateException thrown = new IllegalStateException("outer", new StackOverflowError("too deep"));
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(testerThrowing(thrown), recordingTester(ran), testerFailingWith("another"))
        .build();

    AssertionError failure = failureOf(validator, AGoodPojo.class);

    assertThat(failure.getMessage(), startsWith("2 violations in 1 class:"));
    assertThat(failure.getMessage(), containsString(
        "java.lang.IllegalStateException: outer, caused by java.lang.StackOverflowError: too deep"));
    Assert.assertTrue(Arrays.asList(failure.getSuppressed()).contains(thrown));
    Assert.assertEquals(Collections.singletonList(AGoodPojo.class.getName()), ran);
  }

  @Test
  public void aFailureWithoutAMessageIsReportedWithItsRootCause() {
    Validator validator = ValidatorBuilder.create()
        .with(testerThrowing(new IllegalStateException(null, new IllegalArgumentException("the root"))),
            testerFailingWith("another"))
        .build();

    String report = failureOf(validator, AGoodPojo.class).getMessage();

    assertThat(report, containsString(
        "java.lang.IllegalStateException, caused by java.lang.IllegalArgumentException: the root"));
  }

  @Test
  public void aFailureThatRepeatsItsCausesMessageIsReportedOnce() {
    Validator validator = ValidatorBuilder.create()
        .with(testerThrowing(new IllegalStateException("the root", new IllegalArgumentException("the root"))),
            testerFailingWith("another"))
        .build();

    String report = failureOf(validator, AGoodPojo.class).getMessage();

    assertThat(report, containsString("java.lang.IllegalStateException: the root\n"));
  }

  @Test
  public void aCauseChainThatLoopsIsReportedWithTheLastCauseNotSeenBefore() {
    IllegalStateException wrapper = new IllegalStateException("the wrapper");
    wrapper.initCause(new IllegalArgumentException("the root", wrapper));
    Validator validator = ValidatorBuilder.create()
        .with(testerThrowing(wrapper), testerFailingWith("another"))
        .build();

    String report = failureOf(validator, AGoodPojo.class).getMessage();

    assertThat(report, containsString(
        "java.lang.IllegalStateException: the wrapper, caused by java.lang.IllegalArgumentException: the root"));
  }

  private static Tester testerThrowing(final RuntimeException thrown) {
    return new Tester() {
      public void run(PojoClass pojoClass) {
        throw thrown;
      }
    };
  }

  private static Tester testerFailingWith(final String message) {
    return new Tester() {
      public void run(PojoClass pojoClass) {
        Assert.fail(message);
      }
    };
  }

  private static Tester recordingTester(final List<String> ran) {
    return new Tester() {
      public void run(PojoClass pojoClass) {
        ran.add(pojoClass.getName());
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
