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

package com.openpojo.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.registry.internal.ScopedConfiguration;
import com.openpojo.validation.exception.ValidationException;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class ValidatorBuilderTest {

  @Test
  public void constructorMustBePrivate() {
    PojoClass validatorBuilderPojoClass = PojoClassFactory.getPojoClass(ValidatorBuilder.class);
    for (PojoMethod constructor : validatorBuilderPojoClass.getPojoConstructors())
      Assert.assertTrue(constructor.isPrivate());
  }

  @Test
  public void createReturnsValidatorBuilder() {
    Object validatorBuilder = ValidatorBuilder.create();
    Assert.assertNotNull(validatorBuilder);
    Assert.assertTrue(ValidatorBuilder.class.isAssignableFrom(validatorBuilder.getClass()));
  }

  @Test
  public void withRules_ignoresNullArray() {
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create().with((Rule[]) null);
    Assert.assertEquals(0, validatorBuilder.getRules().size());
  }

  @Test
  public void withRules_ignoresNullArrayEntries() {
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create().with(new Rule[] { null, null });
    Assert.assertEquals(0, validatorBuilder.getRules().size());
  }

  @Test
  public void withRules_persistRules() {
    Rule anyRule = RandomFactory.getRandomValue(Rule.class);
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create().with(anyRule, null);
    Assert.assertEquals(1, validatorBuilder.getRules().size());
  }

  @Test
  public void withTesters_ignoresNullArray() {
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create().with((Tester[]) null);
    Assert.assertEquals(0, validatorBuilder.getTesters().size());
  }

  @Test
  public void withTesters_ignoresNullArrayEntries() {
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create().with(new Tester[] { null, null });
    Assert.assertEquals(0, validatorBuilder.getTesters().size());
  }

  @Test
  public void withTesters_persistRules() {
    Tester anyTester = RandomFactory.getRandomValue(Tester.class);
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create().with(anyTester, null);
    Assert.assertEquals(1, validatorBuilder.getTesters().size());
  }

  @Test
  public void withRandomGenerator_ignoresNull() {
    final List<RandomGeneratorService> ofTheValidator = new ArrayList<RandomGeneratorService>();
    Validator validator = ValidatorBuilder.create().with(new Rule() {
      public void evaluate(PojoClass pojoClass) {
        ofTheValidator.add(ScopedConfiguration.current().getRandomGeneratorService());
      }
    }).withRandomGenerator(null).build();

    validator.validate(PojoClassFactory.getPojoClass(ValidatorBuilderTest.class));

    Assert.assertEquals(Collections.singletonList(null), ofTheValidator);
  }

  @Test
  public void withFieldPrefix_ignoresNullAndEmpty() {
    Assert.assertSame(pojoClassSeenBy(ValidatorBuilder.create()),
        pojoClassSeenBy(ValidatorBuilder.create().withFieldPrefix(null).withFieldPrefix("")));
    Assert.assertNotSame(pojoClassSeenBy(ValidatorBuilder.create()),
        pojoClassSeenBy(ValidatorBuilder.create().withFieldPrefix("m")));
  }

  @Test
  public void aConfiguredValidatorFailsWhenNoClassIsSelected() {
    Validator validator = ValidatorBuilder.create().with(anyRule()).withFieldPrefix("m").build();
    String noClassOfItsOwn = "com.openpojo.validation.internal.subpackagesonly";

    assertNoClasses("No classes to validate in package [" + noClassOfItsOwn + "].",
        () -> validator.validate(noClassOfItsOwn));
    assertNoClasses("No classes were validated.", () -> validator.validate(new ArrayList<PojoClass>()));
    Assert.assertEquals(1, validator.validateRecursively(noClassOfItsOwn).size());
  }

  @Test(expected = ValidationException.class)
  public void build_throwsExceptionIfNoRulesOrTestersAdded() {
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create();
    validatorBuilder.build();
  }

  @Test
  public void build_returnsValidator() {
    ValidatorBuilder validatorBuilder = ValidatorBuilder.create();
    validatorBuilder.with(RandomFactory.getRandomValue(Rule.class));

    Object validator = validatorBuilder.build();

    Assert.assertNotNull(validator);
    Assert.assertTrue(Validator.class.isAssignableFrom(validator.getClass()));
  }

  private static void assertNoClasses(String message, Runnable run) {
    try {
      run.run();
    } catch (AssertionError noClasses) {
      Assert.assertEquals(message, noClasses.getMessage());
      return;
    }
    Assert.fail("a run that validated no class passed");
  }

  /**
   * The PojoClass a validator built with the builder gets for a class while it runs: another one than without the
   * builder's configuration when that configuration changes which methods are accessors.
   */
  private static PojoClass pojoClassSeenBy(ValidatorBuilder builder) {
    final PojoClass[] seen = new PojoClass[1];
    builder.with(new Rule() {
      public void evaluate(PojoClass pojoClass) {
        seen[0] = PojoClassFactory.getPojoClass(ValidatorBuilderTest.class);
      }
    }).build().validate(PojoClassFactory.getPojoClass(ValidatorBuilderTest.class));
    return seen[0];
  }

  private static Rule anyRule() {
    return new Rule() {
      public void evaluate(PojoClass pojoClass) {
      }
    };
  }
}
