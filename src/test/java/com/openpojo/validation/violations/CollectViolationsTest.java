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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.DefaultValuesNullTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.violations.sample.AGoodPojo;
import com.openpojo.validation.violations.sample.AnEnum;
import com.openpojo.validation.violations.sample.OneMissingGetter;
import com.openpojo.validation.violations.sample.ThreeMissingGetters;
import com.openpojo.validation.violations.sample.TwoBrokenGetters;
import com.openpojo.validation.violations.sample.TwoBrokenSetters;
import com.openpojo.validation.violations.sample.TwoNonNullDefaults;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;

public class CollectViolationsTest {

  @Test
  public void threeMissingGettersAreThreeViolationsInOneError() {
    String report = failureOf(validatorWith(new GetterMustExistRule()), ThreeMissingGetters.class).getMessage();

    assertThat(report, startsWith("3 violations in 1 class:"));
    Assert.assertEquals(3, occurrences(report, "is missing a getter"));
    for (String field : Arrays.asList("first", "second", "third"))
      assertThat(report, containsString(ThreeMissingGetters.class.getName() + "." + field + ","));
  }

  @Test
  public void aSingleViolationFailsWithTheMessageItHadBefore() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(OneMissingGetter.class);
    PojoField only = pojoClass.getPojoFields().get(0);

    AssertionError failure = failureOf(validatorWith(new GetterMustExistRule()), OneMissingGetter.class);

    Assert.assertEquals(String.format("[%s] is missing a getter", only), failure.getMessage());
  }

  @Test
  public void everyRuleAndTesterRunsOnAClassThatFails() {
    Validator validator = ValidatorBuilder.create()
        .with(ruleFailingWith("the first rule"), ruleFailingWith("the second rule"))
        .with(testerFailingWith("the first tester"), testerFailingWith("the second tester"))
        .build();

    String report = failureOf(validator, AGoodPojo.class).getMessage();

    assertThat(report, startsWith("4 violations in 1 class:"));
    for (String failure : Arrays.asList("the first rule", "the second rule", "the first tester", "the second tester"))
      assertThat(report, containsString(failure));
  }

  @Test
  public void everyClassIsValidated() {
    Validator validator = validatorWith(new GetterMustExistRule());
    List<PojoClass> pojoClasses = Arrays.asList(PojoClassFactory.getPojoClass(ThreeMissingGetters.class),
        PojoClassFactory.getPojoClass(OneMissingGetter.class));

    String report = failureOf(validator, pojoClasses).getMessage();

    assertThat(report, startsWith("4 violations in 2 classes:"));
    assertThat(report, containsString(ThreeMissingGetters.class.getName() + "\n"));
    assertThat(report, containsString(OneMissingGetter.class.getName() + "\n"));
  }

  @Test
  public void aRuleAndATesterWrittenFor091StillWork() {
    Validator validator = ValidatorBuilder.create()
        .with(ruleFailingWith("an 0.9.1 rule"))
        .with(testerFailingWith("an 0.9.1 tester"))
        .build();

    String report = failureOf(validator, AGoodPojo.class).getMessage();

    assertThat(report, containsString("an 0.9.1 rule"));
    assertThat(report, containsString("an 0.9.1 tester"));
  }

  @Test
  public void aSubclassThatOverridesOnlyTheOldMethodIsStillCalled() {
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule() {
          public void evaluate(PojoClass pojoClass) {
            ran.add("rule");
          }
        })
        .with(new GetterTester() {
          public void run(PojoClass pojoClass) {
            ran.add("tester");
          }
        })
        .build();

    validator.validate(PojoClassFactory.getPojoClass(TwoBrokenGetters.class));

    Assert.assertEquals(Arrays.asList("rule", "tester"), ran);
  }

  @Test
  public void theSameFailureTwiceOnOneClassIsReportedOnce() {
    Validator validator = ValidatorBuilder.create()
        .with(testerFailingWith("the instance could not be made"), testerFailingWith("the instance could not be made"))
        .with(ruleFailingWith("a rule failed"))
        .build();

    String report = failureOf(validator, AGoodPojo.class).getMessage();

    assertThat(report, startsWith("2 violations in 1 class:"));
    Assert.assertEquals(1, occurrences(report, "the instance could not be made"));
  }

  @Test
  public void aClassWithoutViolationsPasses() {
    ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new GetterTester(), new SetterTester(), new DefaultValuesNullTester())
        .build()
        .validate(PojoClassFactory.getPojoClass(AGoodPojo.class));
  }

  @Test
  public void anExceptionIsReportedAndKeptWithItsStackTrace() {
    final IllegalStateException thrown = new IllegalStateException("the class under test threw");
    Validator validator = ValidatorBuilder.create()
        .with(ruleFailingWith("a rule failed"))
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            throw thrown;
          }
        })
        .build();

    AssertionError failure = failureOf(validator, AGoodPojo.class);

    assertThat(failure.getMessage(), containsString("java.lang.IllegalStateException: the class under test threw"));
    Assert.assertTrue(Arrays.asList(failure.getSuppressed()).contains(thrown));
  }

  @Test
  public void aFatalErrorStopsTheRunAtOnce() {
    final OutOfMemoryError fatal = new OutOfMemoryError("pretend the heap ran out");
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            throw fatal;
          }
        }, new Tester() {
          public void run(PojoClass pojoClass) {
            ran.add(pojoClass.getName());
          }
        })
        .build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(AGoodPojo.class));
      Assert.fail("The error should have stopped validation");
    } catch (OutOfMemoryError failure) {
      Assert.assertSame(fatal, failure);
    }
    Assert.assertEquals(Collections.<String>emptyList(), ran);
  }

  @Test
  public void testersReportEveryField() {
    assertTwoViolations(new GetterTester(), TwoBrokenGetters.class, "Getter returned non equal value");
    assertTwoViolations(new SetterTester(), TwoBrokenSetters.class, "Setter test failed, non equal value");
    assertTwoViolations(new DefaultValuesNullTester(), TwoNonNullDefaults.class, "Expected null value");
  }

  @Test
  public void aTesterCalledDirectlyReportsEveryFieldInOneError() {
    try {
      new GetterTester().run(PojoClassFactory.getPojoClass(TwoBrokenGetters.class));
      Assert.fail("The getters should have failed");
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), startsWith("2 violations in 1 class:"));
    }
  }

  @Test
  public void theReportNamesTheSeedWhenTestersRan() {
    String report = failureOf(validatorWith(new GetterTester()), TwoBrokenGetters.class).getMessage();

    assertThat(report, containsString("\nRandom values from " + RandomSource.getRerunFlag() + "."));
  }

  @Test
  public void anEnumGivenToTestersIsReportedAsSkipped() {
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new GetterTester())
        .build();
    List<PojoClass> pojoClasses = Arrays.asList(PojoClassFactory.getPojoClass(OneMissingGetter.class),
        PojoClassFactory.getPojoClass(AnEnum.class));

    String report = failureOf(validator, pojoClasses).getMessage();

    assertThat(report, startsWith("1 violation in 1 class; 1 skipped:"));
    assertThat(report, containsString("\nSkipped:\n  - " + AnEnum.class.getName()
        + ": testers do not run on an interface or an enum."));
  }

  @Test
  public void aSyntheticClassIsReportedAsSkipped() {
    Validator validator = validatorWith(new GetterMustExistRule());
    List<PojoClass> pojoClasses = Arrays.asList(PojoClassFactory.getPojoClass(OneMissingGetter.class),
        aSyntheticPojoClass());

    String report = failureOf(validator, pojoClasses).getMessage();

    assertThat(report, containsString("\nSkipped:\n  - " + ASyntheticStandIn.class.getName()
        + ": a synthetic class, not validated; leave it out with FilterSyntheticClasses."));
  }

  @Test
  public void withoutViolationsSkipsAreOnlyLogged() {
    ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new GetterTester())
        .build()
        .validate(PojoClassFactory.getPojoClass(AnEnum.class));
  }

  private static void assertTwoViolations(Tester tester, Class<?> clazz, String failure) {
    String report = failureOf(validatorWith(tester), clazz).getMessage();

    assertThat(report, startsWith("2 violations in 1 class:"));
    Assert.assertEquals(report, 2, occurrences(report, failure));
  }

  private static Validator validatorWith(Rule rule) {
    return ValidatorBuilder.create().with(rule).build();
  }

  private static Validator validatorWith(Tester tester) {
    return ValidatorBuilder.create().with(tester).build();
  }

  private static AssertionError failureOf(Validator validator, Class<?> clazz) {
    return failureOf(validator, Collections.singletonList(PojoClassFactory.getPojoClass(clazz)));
  }

  private static AssertionError failureOf(Validator validator, List<PojoClass> pojoClasses) {
    try {
      validator.validate(pojoClasses);
    } catch (AssertionError failure) {
      return failure;
    }
    throw new AssertionError("Validation should have failed");
  }

  private static int occurrences(String text, String part) {
    int count = 0;
    for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + 1))
      count++;
    return count;
  }

  private static Rule ruleFailingWith(final String message) {
    return new Rule() {
      public void evaluate(PojoClass pojoClass) {
        Affirm.fail(message);
      }
    };
  }

  private static Tester testerFailingWith(final String message) {
    return new Tester() {
      public void run(PojoClass pojoClass) {
        Affirm.fail(message);
      }
    };
  }

  private static PojoClass aSyntheticPojoClass() {
    return (PojoClass) Proxy.newProxyInstance(PojoClass.class.getClassLoader(), new Class<?>[] { PojoClass.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) {
            if (method.getName().equals("isSynthetic"))
              return true;
            if (method.getName().equals("getClazz"))
              return ASyntheticStandIn.class;
            if (method.getName().equals("getName"))
              return ASyntheticStandIn.class.getName();
            throw new UnsupportedOperationException(method.getName());
          }
        });
  }

  private static class ASyntheticStandIn {
  }
}
