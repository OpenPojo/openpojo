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
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.internal.DefaultValidator;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.violations.sample.AGoodPojo;
import com.openpojo.validation.violations.sample.ThreeMissingGetters;
import com.openpojo.validation.violations.sample.TwoBrokenGetters;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

public class StopAtFirstViolationTest {
  private static final long SEED = 42;
  private static final String SEED_NAMED = "ValidatorBuilder.withSeed(42L)";
  private final List<String> ran = new ArrayList<String>();

  @Test
  public void aRuleStopsAtItsFirstOffendingField() {
    Validator validator = ValidatorBuilder.create().with(new GetterMustExistRule()).stopAtFirstViolation().build();
    PojoClass pojoClass = PojoClassFactory.getPojoClass(ThreeMissingGetters.class);

    AssertionError failure = failureOf(validator, pojoClass);

    Assert.assertEquals(String.format("[%s] is missing a getter", pojoClass.getPojoFields().get(0)),
        failure.getMessage());
  }

  @Test
  public void nothingRunsAfterTheFirstViolation() {
    Validator validator = ValidatorBuilder.create()
        .with(recordingRule("the first rule"), failing("a rule failed"), recordingRule("a later rule"))
        .with(recordingTester("a tester"))
        .stopAtFirstViolation()
        .build();

    try {
      validator.validate(Arrays.asList(PojoClassFactory.getPojoClass(AGoodPojo.class),
          PojoClassFactory.getPojoClass(TwoBrokenGetters.class)));
      Assert.fail("The rule should have failed validation");
    } catch (AssertionError failure) {
      Assert.assertEquals("a rule failed", failure.getMessage());
    }
    Assert.assertEquals(Collections.singletonList("the first rule on AGoodPojo"), ran);
  }

  @Test
  public void aTesterStopsAtItsFirstOffendingFieldAndNamesTheSeed() {
    Validator validator = ValidatorBuilder.create().with(new GetterTester()).stopAtFirstViolation().withSeed(SEED)
        .build();
    PojoClass pojoClass = PojoClassFactory.getPojoClass(TwoBrokenGetters.class);

    String message = failureOf(validator, pojoClass).getMessage();

    assertThat(message, containsString("field=[" + pojoClass.getPojoFields().get(0) + "]"));
    assertThat(message, containsString("(random values from " + SEED_NAMED + ")"));
    assertThat(message, not(containsString(pojoClass.getPojoFields().get(1).getName() + ",")));
  }

  @Test
  public void anExceptionFromATesterIsThrownAsItIsWithTheSeed() {
    final IllegalStateException thrown = new IllegalStateException("the class under test threw");
    Validator validator = ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            throw thrown;
          }
        }, recordingTester("a later tester"))
        .stopAtFirstViolation()
        .withSeed(SEED)
        .build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(AGoodPojo.class));
      Assert.fail("The tester should have failed validation");
    } catch (IllegalStateException failure) {
      Assert.assertSame(thrown, failure);
      Assert.assertEquals("Random values from " + SEED_NAMED, failure.getSuppressed()[0].getMessage());
    }
    Assert.assertEquals(Collections.<String>emptyList(), ran);
  }

  @Test
  public void aValidatorMadeDirectlyStopsAtTheFirstViolationWhenAsked() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(ThreeMissingGetters.class);

    try {
      new DefaultValidator(Collections.<Rule>singletonList(new GetterMustExistRule()),
          Collections.<Tester>emptyList(), true).validate(Collections.singletonList(pojoClass));
      Assert.fail("The rule should have failed validation");
    } catch (AssertionError failure) {
      Assert.assertEquals(String.format("[%s] is missing a getter", pojoClass.getPojoFields().get(0)),
          failure.getMessage());
    }
  }

  @Test
  public void aValidatorMadeDirectlyCollectsEveryViolationOtherwise() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(ThreeMissingGetters.class);

    try {
      new DefaultValidator(Collections.<Rule>singletonList(new GetterMustExistRule()),
          Collections.<Tester>emptyList(), false).validate(Collections.singletonList(pojoClass));
      Assert.fail("The rule should have failed validation");
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("3 violations in 1 class:"));
    }
  }

  @Test
  public void withoutItEveryViolationIsCollected() {
    Validator validator = ValidatorBuilder.create().with(new GetterMustExistRule()).build();

    String message = failureOf(validator, PojoClassFactory.getPojoClass(ThreeMissingGetters.class)).getMessage();

    assertThat(message, containsString("3 violations in 1 class:"));
  }

  private static AssertionError failureOf(Validator validator, PojoClass pojoClass) {
    try {
      validator.validate(pojoClass);
    } catch (AssertionError failure) {
      return failure;
    }
    throw new AssertionError("Validation should have failed");
  }

  private Rule recordingRule(String name) {
    return new Recording(name);
  }

  private Tester recordingTester(String name) {
    return new Recording(name);
  }

  private static Rule failing(final String message) {
    return new Rule() {
      public void evaluate(PojoClass pojoClass) {
        Affirm.fail(message);
      }
    };
  }

  private class Recording implements Rule, Tester {
    private final String name;

    private Recording(String name) {
      this.name = name;
    }

    public void evaluate(PojoClass pojoClass) {
      ran.add(name + " on " + pojoClass.getClazz().getSimpleName());
    }

    public void run(PojoClass pojoClass) {
      ran.add(name + " on " + pojoClass.getClazz().getSimpleName());
    }
  }
}
