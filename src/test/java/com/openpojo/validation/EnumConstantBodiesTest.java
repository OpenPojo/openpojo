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

package com.openpojo.validation;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.filters.FilterEnum;
import com.openpojo.reflection.filters.FilterNonConcrete;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.JavaTypes;
import com.openpojo.validation.enumbodies.classinbody.Strategy;
import com.openpojo.validation.enumbodies.sampleclasses.Operation;
import com.openpojo.validation.enumbodies.sampleclasses.Sum;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * An enum whose constants have bodies: the compiler makes a class for each such constant, whose superclass is the
 * enum. The filters that leave enums out leave that class out too, and the validator runs rules on it and no testers.
 */
public class EnumConstantBodiesTest {
  private static final String SAMPLES = Operation.class.getPackage().getName();
  private static final Class<?> CLASS_OF_ADD = Operation.ADD.getClass();
  private static final List<Class<?>> CLASSES_OF_CONSTANTS = Arrays.<Class<?>>asList(CLASS_OF_ADD,
      Operation.SUBTRACT.getClass(), OneOfTwo.WITH_BODY.getClass(), WithAField.ON.getClass());

  @Test
  public void theCompilerMakesAClassForAConstantWithABody() {
    Assert.assertNotSame(Operation.class, CLASS_OF_ADD);
    Assert.assertSame(Operation.class, CLASS_OF_ADD.getSuperclass());
    Assert.assertFalse(CLASS_OF_ADD.isEnum());
    Assert.assertSame(OneOfTwo.class, OneOfTwo.PLAIN.getClass());
    Assert.assertNotSame(OneOfTwo.class, OneOfTwo.WITH_BODY.getClass());
  }

  @Test
  public void pojoClassAnswersForTheClassOfAConstantAsTheJdkDoes() {
    for (Class<?> ofAConstant : CLASSES_OF_CONSTANTS) {
      PojoClass pojoClass = PojoClassFactory.getPojoClass(ofAConstant);
      Assert.assertFalse(ofAConstant.getName(), pojoClass.isEnum());
      Assert.assertTrue(ofAConstant.getName(), pojoClass.isConcrete());
    }
  }

  @Test
  public void theClassOfAConstantWithABodyIsRecognised() {
    for (Class<?> ofAConstant : CLASSES_OF_CONSTANTS)
      Assert.assertTrue(ofAConstant.getName(), JavaTypes.isEnumConstantBody(ofAConstant));
  }

  @Test
  public void noOtherClassIsTakenForTheClassOfAConstant() {
    for (Class<?> other : Arrays.<Class<?>>asList(Operation.class, OneOfTwo.class, OneOfTwo.PLAIN.getClass(),
        WithAnAnonymousClass.ONLY.task.getClass(), Strategy.FAST.task().getClass(), Sum.class, Object.class,
        Enum.class, Runnable.class, int.class))
      Assert.assertFalse(other.getName(), JavaTypes.isEnumConstantBody(other));
    Assert.assertFalse(JavaTypes.isEnumConstantBody(null));
  }

  @Test
  public void eachFilterLeavesTheClassOfAConstantOutAndKeepsABean() {
    for (PojoClassFilter filter : Arrays.asList(new FilterEnum(), new FilterNonConcrete())) {
      for (Class<?> ofAConstant : CLASSES_OF_CONSTANTS)
        Assert.assertFalse(ofAConstant.getName(), filter.include(PojoClassFactory.getPojoClass(ofAConstant)));
      Assert.assertTrue(filter.include(PojoClassFactory.getPojoClass(Sum.class)));
    }
  }

  @Test
  public void eachFilterKeepsAConcreteStandInThatAnswersNoClass() {
    PojoClass standIn = aConcreteStandInWithoutAClass();

    Assert.assertNull(standIn.getClazz());
    Assert.assertTrue(new FilterEnum().include(standIn));
    Assert.assertTrue(new FilterNonConcrete().include(standIn));
  }

  @Test
  public void aPackageScanListsTheClassesOfTheConstantsAndBothFiltersLeaveThemOut() {
    Assert.assertEquals(names(Operation.class, CLASS_OF_ADD, Operation.SUBTRACT.getClass(), Sum.class),
        names(PojoClassFactory.getPojoClasses(SAMPLES)));

    Assert.assertEquals(names(Sum.class), names(PojoClassFactory.getPojoClasses(SAMPLES, new FilterEnum())));
    Assert.assertEquals(names(Sum.class), names(PojoClassFactory.getPojoClasses(SAMPLES, new FilterNonConcrete())));
  }

  @Test
  public void aPackageThatHoldsSuchAnEnumPassesRulesAndTesters() {
    rulesAndTesters().validate(SAMPLES);
    rulesAndTesters().validate(SAMPLES, new FilterEnum());
    rulesAndTesters().validate(SAMPLES, new FilterNonConcrete());
  }

  @Test
  public void aPackageRunRunsItsTestersOnTheBeanAlone() {
    CountingTester tester = new CountingTester();

    ValidatorBuilder.create().with(tester).build().validate(SAMPLES);

    Assert.assertEquals(1, tester.runs);
  }

  @Test
  public void rulesRunOnTheClassOfAConstantAndTestersDoNot() {
    CountingRule rule = new CountingRule();
    CountingTester tester = new CountingTester();

    ValidatorBuilder.create().with(rule).with(tester).build().validate(PojoClassFactory.getPojoClass(CLASS_OF_ADD));

    Assert.assertEquals(1, rule.evaluations);
    Assert.assertEquals(0, tester.runs);
  }

  @Test
  public void aRunOfRulesAloneDoesNotAskAStandInForItsClass() {
    CountingRule rule = new CountingRule();

    ValidatorBuilder.create().with(rule).build().validate(aStandInThatKnowsNoClass());

    Assert.assertEquals(1, rule.evaluations);
  }

  @Test
  public void aRuleReportsAFieldThatABodyDeclares() {
    try {
      ValidatorBuilder.create().with(new GetterMustExistRule()).build()
          .validate(PojoClassFactory.getPojoClass(WithAField.ON.getClass()));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString(WithAField.ON.getClass().getName() + ".count"));
      assertThat(expected.getMessage(), containsString("is missing a getter"));
      return;
    }
    Assert.fail("Expected the rule to report the field a constant's body declares");
  }

  @Test
  public void testersAloneOnTheClassOfAConstantFailAndTheReportNamesItAsSkipped() {
    CountingTester tester = new CountingTester();
    try {
      ValidatorBuilder.create().with(tester).build().validate(PojoClassFactory.getPojoClass(CLASS_OF_ADD));
    } catch (AssertionError expected) {
      Assert.assertEquals("No classes were validated.\nSkipped:\n  - " + CLASS_OF_ADD.getName()
          + ": testers do not run on the class of an enum constant.", expected.getMessage());
      Assert.assertEquals(0, tester.runs);
      return;
    }
    Assert.fail("Expected a run of testers alone on the class of a constant to fail");
  }

  @Test
  public void aRuleThatReadsTheConstantsOfWhatIsEnumNamesPassesOnSuchAPackage() {
    ValidatorBuilder.create().with(new EveryEnumHasAConstant()).build().validate(SAMPLES);
  }

  @Test
  public void aRandomValueOfTheClassOfAConstantIsThatConstant() {
    Assert.assertSame(Operation.ADD, RandomFactory.getRandomValue(CLASS_OF_ADD));
    Assert.assertSame(Operation.SUBTRACT, RandomFactory.getRandomValue(Operation.SUBTRACT.getClass()));
    Assert.assertSame(OneOfTwo.WITH_BODY, RandomFactory.getRandomValue(OneOfTwo.WITH_BODY.getClass()));
  }

  @Test
  public void aPackageWithAClassDeclaredInTheBodyOfAConstantPassesRulesAndTesters() {
    String classInBody = Strategy.class.getPackage().getName();
    CountingTester tester = new CountingTester();

    rulesAndTesters().validate(classInBody);
    rulesAndTesters().validate(classInBody, new FilterEnum());
    rulesAndTesters().validate(classInBody, new FilterNonConcrete());
    ValidatorBuilder.create().with(tester).build().validate(classInBody);

    Assert.assertEquals(1, tester.runs);
  }

  private static Validator rulesAndTesters() {
    return ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new SetterMustExistRule())
        .with(new SetterTester())
        .with(new GetterTester())
        .build();
  }

  /**
   * A PojoClass of a caller's own, as tests stand in for one: it answers what a run of rules asks and nothing else.
   */
  private static PojoClass aStandInThatKnowsNoClass() {
    return (PojoClass) Proxy.newProxyInstance(PojoClass.class.getClassLoader(), new Class<?>[] { PojoClass.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] arguments) {
            if (method.getName().equals("getPojoFields"))
              return Collections.emptyList();
            if (method.getReturnType() == boolean.class)
              return false;
            throw new UnsupportedOperationException(method.getName());
          }
        });
  }

  /**
   * A PojoClass of a caller's own that is concrete and answers null for its class, as a mock does.
   */
  private static PojoClass aConcreteStandInWithoutAClass() {
    return (PojoClass) Proxy.newProxyInstance(PojoClass.class.getClassLoader(), new Class<?>[] { PojoClass.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] arguments) {
            return method.getReturnType() == boolean.class ? method.getName().equals("isConcrete") : null;
          }
        });
  }

  private static Set<String> names(List<PojoClass> pojoClasses) {
    Set<String> names = new TreeSet<String>();
    for (PojoClass pojoClass : pojoClasses)
      names.add(pojoClass.getClazz().getName());
    return names;
  }

  private static Set<String> names(Class<?>... classes) {
    Set<String> names = new TreeSet<String>();
    for (Class<?> clazz : classes)
      names.add(clazz.getName());
    return names;
  }

  /**
   * Only one of its two constants has a body, so only that one has a class of its own.
   */
  enum OneOfTwo {
    PLAIN,
    WITH_BODY {
      @Override
      public String toString() {
        return "with a body";
      }
    }
  }

  /**
   * The body of its constant declares a field, which rules see.
   */
  enum WithAField {
    ON {
      private int count;

      @Override
      int next() {
        return ++count;
      }
    };

    abstract int next();
  }

  /**
   * It encloses an anonymous class that is not the body of a constant.
   */
  enum WithAnAnonymousClass {
    ONLY;

    private final Runnable task = new Runnable() {
      public void run() {
      }
    };
  }

  private static class CountingRule implements Rule {
    private int evaluations;

    public void evaluate(PojoClass pojoClass) {
      evaluations++;
    }
  }

  /**
   * A rule of a user's own that takes {@code PojoClass.isEnum()} to mean that the class has constants.
   */
  private static class EveryEnumHasAConstant implements Rule {
    public void evaluate(PojoClass pojoClass) {
      if (pojoClass.isEnum())
        Assert.assertTrue(pojoClass.getName(), pojoClass.getClazz().getEnumConstants().length > 0);
    }
  }

  private static class CountingTester implements Tester {
    private int runs;

    public void run(PojoClass pojoClass) {
      runs++;
    }
  }
}
