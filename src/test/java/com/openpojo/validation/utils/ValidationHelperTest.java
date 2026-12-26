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

package com.openpojo.validation.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.internal.DefaultValidator;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.utils.sample.AnAbstractPerson;
import com.openpojo.validation.violations.sample.AnEnum;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

public class ValidationHelperTest {
  private static final String ASM_REFUSAL = "Cannot generate a subclass of [some.AbstractClass]: ASM is not on the classpath";

  @Before
  public void setup() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
  }

  @Test
  public void testIsStaticFinal() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(StaticFinalData.class);
    List<PojoField> pojoFields = pojoClass.getPojoFields();
    Assert.assertEquals(4, pojoFields.size());
    for (PojoField fieldEntry : pojoFields) {
      if (fieldEntry.getName().equals("staticAndNotFinal")) {
        Assert.assertTrue("Static and not Final test failed!!",
            fieldEntry.isStatic()
                && !fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("notStaticAndNotFinal")) {
        Assert.assertTrue("Not static OR final test failed!!",
            !fieldEntry.isStatic()
                && !fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("STATIC_AND_FINAL")) {
        Assert.assertTrue("Static AND Final test failed!!!",
            fieldEntry.isStatic()
                && fieldEntry.isFinal()
                && ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("finalAndNotStatic")) {
        Assert.assertTrue("Final and not Static test failed!!",
            !fieldEntry.isStatic()
                && fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
    }
  }

  @Test
  public void makesAnInstanceThroughTheFullestOrTheBarestConstructor() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(TwoConstructors.class);

    Assert.assertEquals("fullest", ((TwoConstructors) ValidationHelper.getMostCompleteInstance(pojoClass)).madeBy);
    Assert.assertEquals("barest", ((TwoConstructors) ValidationHelper.getBasicInstance(pojoClass)).madeBy);
  }

  @Test
  public void aRunOnNoClassesFails() {
    assertNoneValidated("No classes were validated.", new ArrayList<PojoClass>(), rules(new CountingRule()),
        testers(new CountingTester()));
  }

  @Test
  public void aRunWithNoRuleAndNoTesterFails() {
    assertNoneValidated("No classes were validated.", classes(StaticFinalData.class), new ArrayList<Rule>(),
        new ArrayList<Tester>());
  }

  @Test
  public void testersAloneOnInterfacesAndEnumsFail() {
    CountingTester tester = new CountingTester();

    assertNoneValidated("No classes were validated.\nSkipped:"
        + "\n  - " + Tester.class.getName() + ": testers do not run on an interface or an enum."
        + "\n  - " + AnEnum.class.getName() + ": testers do not run on an interface or an enum.",
        classes(Tester.class, AnEnum.class), new ArrayList<Rule>(), testers(tester));
    Assert.assertEquals(0, tester.runs);
  }

  @Test
  public void aRuleOnAnInterfaceOrAnEnumIsARunThatValidated() {
    CountingRule rule = new CountingRule();
    CountingTester tester = new CountingTester();

    new DefaultValidator(rules(rule), testers(tester)).validate(classes(Tester.class, AnEnum.class));

    Assert.assertEquals(2, rule.evaluations);
    Assert.assertEquals(0, tester.runs);
  }

  @Test
  public void aRuleAloneOrATesterAloneOnAClassIsARunThatValidated() {
    CountingRule rule = new CountingRule();
    CountingTester tester = new CountingTester();

    new DefaultValidator(rules(rule), new ArrayList<Tester>()).validate(classes(StaticFinalData.class));
    new DefaultValidator(new ArrayList<Rule>(), testers(tester)).validate(classes(StaticFinalData.class));
    ValidationHelper.runValidation(PojoClassFactory.getPojoClass(StaticFinalData.class), rules(rule),
        new ArrayList<Tester>());

    Assert.assertEquals(2, rule.evaluations);
    Assert.assertEquals(1, tester.runs);
  }

  @Test
  public void oneValidatedClassIsEnoughBesideClassesThatWereSkipped() {
    CountingTester tester = new CountingTester();

    new DefaultValidator(new ArrayList<Rule>(), testers(tester))
        .validate(classes(Tester.class, StaticFinalData.class, AnEnum.class));

    Assert.assertEquals(1, tester.runs);
  }

  @Test
  public void anAbstractClassWithoutUsableASMFailsSuggestingFilterNonConcrete() {
    String message = validateWithASMRefused(AnAbstractPerson.class);
    assertThat(message, containsString("[" + AnAbstractPerson.class.getName() + "]"));
    assertThat(message, containsString(ASM_REFUSAL));
    assertThat(message, containsString("FilterNonConcrete"));
  }

  @Test
  public void aConcreteClassWithoutUsableASMFailsSuggestingARandomGenerator() {
    String message = validateWithASMRefused(this.getClass());
    assertThat(message, containsString("[" + this.getClass().getName() + "]"));
    assertThat(message, containsString(ASM_REFUSAL));
    assertThat(message, containsString("RandomFactory.addRandomGenerator"));
    assertThat(message, not(containsString("FilterNonConcrete")));
  }

  @Test
  public void theWayToFixASMComesFromTheRefusalAlone() {
    String message = validateWithASMRefused(AnAbstractPerson.class);
    assertThat(message, not(containsString("9.x")));
    assertThat(message, not(containsString("org.ow2.asm")));
  }

  @Test
  public void whenASMIsUnusableTheOtherTestersSkipThatClassAndTheNextClassIsValidated() {
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            if (pojoClass.getClazz() == AnAbstractPerson.class)
              throw ReflectionException.getInstance("wrapped", ASMNotLoadedException.getInstance(ASM_REFUSAL));
            Assert.fail("the next class failed too");
          }
        }, new Tester() {
          public void run(PojoClass pojoClass) {
            ran.add(pojoClass.getClazz().getSimpleName());
          }
        }).build();

    try {
      validator.validate(Arrays.asList(PojoClassFactory.getPojoClass(AnAbstractPerson.class),
          PojoClassFactory.getPojoClass(StaticFinalData.class)));
      Assert.fail("Validation should fail when ASM is unusable");
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString(ASM_REFUSAL));
      assertThat(failure.getMessage(), containsString("the next class failed too"));
    }
    Assert.assertEquals(Collections.singletonList(StaticFinalData.class.getSimpleName()), ran);
  }

  private static String validateWithASMRefused(Class<?> clazz) {
    Validator validator = ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            throw ReflectionException.getInstance("wrapped", ASMNotLoadedException.getInstance(ASM_REFUSAL));
          }
        }).build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError failure) {
      return failure.getMessage();
    }
    throw new AssertionError("Validation should fail when ASM is unusable");
  }

  private static void assertNoneValidated(String message, List<PojoClass> pojoClasses, List<Rule> rules,
                                          List<Tester> testers) {
    try {
      new DefaultValidator(rules, testers).validate(pojoClasses);
    } catch (AssertionError noneValidated) {
      Assert.assertEquals(message, noneValidated.getMessage());
      return;
    }
    Assert.fail("a run that validated no class passed");
  }

  private static List<PojoClass> classes(Class<?>... classes) {
    List<PojoClass> pojoClasses = new ArrayList<PojoClass>();
    for (Class<?> clazz : classes)
      pojoClasses.add(PojoClassFactory.getPojoClass(clazz));
    return pojoClasses;
  }

  private static List<Rule> rules(Rule rule) {
    return Collections.singletonList(rule);
  }

  private static List<Tester> testers(Tester tester) {
    return Collections.singletonList(tester);
  }

  private static class CountingRule implements Rule {
    private int evaluations;

    public void evaluate(PojoClass pojoClass) {
      evaluations++;
    }
  }

  private static class CountingTester implements Tester {
    private int runs;

    public void run(PojoClass pojoClass) {
      runs++;
    }
  }

  private static class StaticFinalData {

    @SuppressWarnings("unused")
    private static int staticAndNotFinal = 0;

    @SuppressWarnings("unused")
    private int notStaticAndNotFinal;

    @SuppressWarnings("unused")
    private static final int STATIC_AND_FINAL = 0;

    @SuppressWarnings("unused")
    private final int finalAndNotStatic = 0;
  }

  public static class TwoConstructors {
    private final String madeBy;

    public TwoConstructors() {
      madeBy = "barest";
    }

    public TwoConstructors(int size) {
      madeBy = "fullest";
    }
  }
}
