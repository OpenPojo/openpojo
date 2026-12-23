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

package com.openpojo.validation.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.internal.sample.DummyClass;
import com.openpojo.validation.internal.sample.subpackage.AnotherDummyClass;
import com.openpojo.validation.internal.subpackagesonly.model.MovedClass;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.Matchers.startsWith;

public class DefaultValidatorTest {
  private static final String SAMPLE = DummyClass.class.getPackage().getName();
  private static final String SUB_PACKAGES_ONLY = "com.openpojo.validation.internal.subpackagesonly";
  private static final String PACKAGE_INFO_ONLY = "com.openpojo.validation.internal.packageinfoonly";
  private static final String NONE_VALIDATED_BUT_PACKAGE_INFO = "No classes were validated.\nSkipped:\n  - "
      + PACKAGE_INFO_ONLY + ".package-info: a synthetic class, not validated; leave it out with "
      + "FilterSyntheticClasses.";
  private static final PojoClassFilter KEEPS_NOTHING = new PojoClassFilter() {
    public boolean include(PojoClass pojoClass) {
      return false;
    }
  };

  @Test
  public void rulesAndTestersAreTriggeredWhenValidation() {
    TesterSpy testerSpy = new TesterSpy();
    List<Tester> testers = new ArrayList<Tester>();
    testers.add(testerSpy);

    RuleSpy ruleSpy = new RuleSpy();
    List<Rule> rules = new ArrayList<Rule>();
    rules.add(ruleSpy);

    FilterSpy filterSpy = new FilterSpy();

    DefaultValidator defaultValidator = new DefaultValidator(rules, testers);
    String packageName = this.getClass().getPackage().getName() + ".sample";
    List<PojoClass> validatedPojoClasses = defaultValidator.validate(packageName, filterSpy);

    Assert.assertEquals(1, validatedPojoClasses.size());
    Assert.assertEquals(validatedPojoClasses.get(0), PojoClassFactory.getPojoClass(DummyClass.class));
    assertInvokedClasses(testerSpy.getInvocations(), DummyClass.class.getName());
    assertInvokedClasses(ruleSpy.getInvocations(), DummyClass.class.getName());
    assertInvokedClasses(filterSpy.getInvocations(), DummyClass.class.getName());
  }

  @Test
  public void rulesAndTestersAreTriggeredWhenValidationIsRunRecursively() {
    TesterSpy testerSpy = new TesterSpy();
    List<Tester> testers = new ArrayList<Tester>();
    testers.add(testerSpy);

    RuleSpy ruleSpy = new RuleSpy();
    List<Rule> rules = new ArrayList<Rule>();
    rules.add(ruleSpy);

    FilterSpy filterSpy = new FilterSpy();

    DefaultValidator defaultValidator = new DefaultValidator(rules, testers);
    String packageName = this.getClass().getPackage().getName() + ".sample";
    List<PojoClass> validatedPojoClasses = defaultValidator.validateRecursively(packageName, filterSpy);

    Assert.assertEquals(2, validatedPojoClasses.size());
    Assert.assertTrue(validatedPojoClasses.contains(PojoClassFactory.getPojoClass(DummyClass.class)));
    Assert.assertTrue(validatedPojoClasses.contains(PojoClassFactory.getPojoClass(AnotherDummyClass.class)));

    assertInvokedClasses(testerSpy.getInvocations(), DummyClass.class.getName(), AnotherDummyClass.class.getName());
    assertInvokedClasses(ruleSpy.getInvocations(), DummyClass.class.getName(), AnotherDummyClass.class.getName());
    assertInvokedClasses(filterSpy.getInvocations(), DummyClass.class.getName(), AnotherDummyClass.class.getName());
  }

  @Test
  public void eachValidateOverloadRunsWithoutCallingAnother() {
    RuleSpy ruleSpy = new RuleSpy();
    OverloadSpy validator = new OverloadSpy(ruleSpy);
    String packageName = this.getClass().getPackage().getName() + ".sample";
    PojoClass dummyClass = PojoClassFactory.getPojoClass(DummyClass.class);

    validator.validate(dummyClass);
    validator.validate(Collections.singletonList(dummyClass));
    validator.validate(packageName);
    validator.validateRecursively(packageName);

    Assert.assertEquals(Arrays.asList("validate(PojoClass)", "validate(List)", "validate(String)",
        "validateRecursively(String)"), validator.calls);
    String dummy = DummyClass.class.getName();
    Assert.assertEquals(Arrays.asList(dummy, dummy, dummy, dummy, AnotherDummyClass.class.getName()),
        ruleSpy.getInvocations());
  }

  @Test
  public void aSubclassThatValidatesAListOneClassAtATimeDoesNotRecurse() {
    RuleSpy ruleSpy = new RuleSpy();
    DefaultValidator validator = new OneAtATimeValidator(ruleSpy);
    PojoClass dummyClass = PojoClassFactory.getPojoClass(DummyClass.class);
    PojoClass anotherDummyClass = PojoClassFactory.getPojoClass(AnotherDummyClass.class);

    validator.validate(dummyClass);
    validator.validate(Arrays.asList(dummyClass, anotherDummyClass));

    Assert.assertEquals(Arrays.asList(DummyClass.class.getName(), DummyClass.class.getName(),
        AnotherDummyClass.class.getName()), ruleSpy.getInvocations());
  }

  @Test
  public void aPackageThatHoldsOnlySubPackagesFails() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());

    assertNoClasses("No classes to validate in package [" + SUB_PACKAGES_ONLY + "].",
        () -> validator.validate(SUB_PACKAGES_ONLY));

    Assert.assertEquals(Collections.singletonList(PojoClassFactory.getPojoClass(MovedClass.class)),
        validator.validateRecursively(SUB_PACKAGES_ONLY));
  }

  @Test
  public void aPackageNameWithATrailingDotFails() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());

    assertNoClasses("No classes to validate in package [" + SAMPLE + ".].", () -> validator.validate(SAMPLE + "."));
  }

  @Test
  public void anEmptyPackageNameFails() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());

    assertNoClasses("No classes to validate in package [].", () -> validator.validate(""));
  }

  /**
   * Where the file system tells upper case from lower, the package is not there at all; where it does not, the
   * package is found and none of its classes can be loaded under that name, which the run names them for (#294).
   */
  @Test
  public void aPackageNameInTheWrongCaseFails() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());
    String wrongCase = SAMPLE.replace(".sample", ".Sample");

    try {
      validator.validate(wrongCase);
    } catch (ReflectionException expected) {
      if (!expected.getMessage().equals("Package [" + wrongCase + "] is not valid"))
        Assert.assertThat(expected.getMessage(),
            startsWith("Package [" + wrongCase + "] has classes that cannot be loaded:\n  Class [" + wrongCase + "."));
      return;
    }
    Assert.fail("a run that validated no class passed");
  }

  @Test
  public void filtersThatKeepNothingFail() {
    RuleSpy ruleSpy = new RuleSpy();
    DefaultValidator validator = new DefaultValidator(rules(ruleSpy), new ArrayList<Tester>());

    assertNoClasses("No classes to validate in package [" + SAMPLE + "] with 1 filter.",
        () -> validator.validate(SAMPLE, KEEPS_NOTHING));
    assertNoClasses("No classes to validate in package [" + SAMPLE + "] with 2 filters.",
        () -> validator.validate(SAMPLE, new FilterSpy(), KEEPS_NOTHING));
    assertNoClasses("No classes to validate in package [" + SAMPLE + "] and its sub-packages with 1 filter.",
        () -> validator.validateRecursively(SAMPLE, KEEPS_NOTHING));
    assertNoClasses("No classes to validate in package [" + SAMPLE + "] and its sub-packages with 2 filters.",
        () -> validator.validateRecursively(SAMPLE, new FilterSpy(), KEEPS_NOTHING));
    Assert.assertEquals(Collections.emptyList(), ruleSpy.getInvocations());
  }

  @Test
  public void aRecursiveRunOnAPackageWithNoClassBelowItFails() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());

    assertNoClasses("No classes to validate in package [" + SAMPLE + ".] and its sub-packages.",
        () -> validator.validateRecursively(SAMPLE + "."));
  }

  @Test
  public void aNullFilterArrayIsNoFilters() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());

    assertNoClasses("No classes to validate in package [" + SUB_PACKAGES_ONLY + "].",
        () -> validator.validate(SUB_PACKAGES_ONLY, (PojoClassFilter[]) null));
    assertNoClasses("No classes to validate in package [" + SAMPLE + ".] and its sub-packages.",
        () -> validator.validateRecursively(SAMPLE + ".", (PojoClassFilter[]) null));
  }

  @Test
  public void theMessageCountsTheFiltersThatWereApplied() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());

    assertNoClasses("No classes to validate in package [" + SUB_PACKAGES_ONLY + "].",
        () -> validator.validate(SUB_PACKAGES_ONLY, (PojoClassFilter) null));
    assertNoClasses("No classes to validate in package [" + SAMPLE + "] with 1 filter.",
        () -> validator.validate(SAMPLE, null, KEEPS_NOTHING, KEEPS_NOTHING));
    assertNoClasses("No classes to validate in package [" + SAMPLE + "] and its sub-packages with 1 filter.",
        () -> validator.validateRecursively(SAMPLE, null, KEEPS_NOTHING, KEEPS_NOTHING));
  }

  @Test
  public void anEmptyListFails() {
    DefaultValidator validator = new DefaultValidator(rules(new RuleSpy()), new ArrayList<Tester>());

    assertNoClasses("No classes were validated.", () -> validator.validate(new ArrayList<PojoClass>()));
  }

  @Test
  public void aPackageThatHoldsOnlyAPackageInfoFails() {
    RuleSpy ruleSpy = new RuleSpy();
    DefaultValidator validator = new DefaultValidator(rules(ruleSpy), new ArrayList<Tester>());

    assertNoClasses(NONE_VALIDATED_BUT_PACKAGE_INFO, () -> validator.validate(PACKAGE_INFO_ONLY));
    assertNoClasses(NONE_VALIDATED_BUT_PACKAGE_INFO, () -> validator.validateRecursively(PACKAGE_INFO_ONLY));
    assertNoClasses("No classes to validate in package [" + PACKAGE_INFO_ONLY + "] with 1 filter.",
        () -> validator.validate(PACKAGE_INFO_ONLY, new FilterPackageInfo()));
    Assert.assertEquals(Collections.emptyList(), ruleSpy.getInvocations());
  }

  @Test
  public void aSyntheticClassOnItsOwnFails() {
    RuleSpy ruleSpy = new RuleSpy();
    DefaultValidator validator = new DefaultValidator(rules(ruleSpy), new ArrayList<Tester>());
    PojoClass packageInfo = PojoClassFactory.getPojoClasses(PACKAGE_INFO_ONLY).get(0);

    assertNoClasses(NONE_VALIDATED_BUT_PACKAGE_INFO, () -> validator.validate(packageInfo));
    assertNoClasses(NONE_VALIDATED_BUT_PACKAGE_INFO, () -> validator.validate(Collections.singletonList(packageInfo)));
    Assert.assertEquals(Collections.emptyList(), ruleSpy.getInvocations());
  }

  @Test
  public void aSyntheticClassBesideAnotherIsLeftOutOfTheRun() {
    RuleSpy ruleSpy = new RuleSpy();
    DefaultValidator validator = new DefaultValidator(rules(ruleSpy), new ArrayList<Tester>());
    PojoClass packageInfo = PojoClassFactory.getPojoClasses(PACKAGE_INFO_ONLY).get(0);

    validator.validate(Arrays.asList(packageInfo, PojoClassFactory.getPojoClass(DummyClass.class)));

    Assert.assertEquals(Collections.singletonList(DummyClass.class.getName()), ruleSpy.getInvocations());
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

  private void assertInvokedClasses(List<String> invocations, String... classNames) {
    Assert.assertEquals(classNames.length, invocations.size());

    for (String className : classNames)
      Assert.assertTrue("Could not find call for class [" + className + "]", invocations.contains(className));
  }

  private static class TesterSpy implements Tester {
    private List<String> invocations = new ArrayList<String>();

    public void run(PojoClass pojoClass) {
      invocations.add(pojoClass.getName());
    }

    List<String> getInvocations() {
      return invocations;
    }
  }

  private static class RuleSpy implements Rule {
    private List<String> invocations = new ArrayList<String>();

    public void evaluate(PojoClass pojoClass) {
      invocations.add(pojoClass.getName());
    }

    List<String> getInvocations() {
      return invocations;
    }
  }

  private static class FilterSpy implements PojoClassFilter {
    private List<String> invocations = new ArrayList<String>();

    public boolean include(PojoClass pojoClass) {
      invocations.add(pojoClass.getName());
      return true;
    }

    List<String> getInvocations() {
      return invocations;
    }
  }

  private static List<Rule> rules(Rule rule) {
    List<Rule> rules = new ArrayList<Rule>();
    rules.add(rule);
    return rules;
  }

  private static class OverloadSpy extends DefaultValidator {
    private final List<String> calls = new ArrayList<String>();

    OverloadSpy(Rule rule) {
      super(rules(rule), new ArrayList<Tester>());
    }

    @Override
    public void validate(PojoClass pojoClass) {
      calls.add("validate(PojoClass)");
      super.validate(pojoClass);
    }

    @Override
    public void validate(List<PojoClass> pojoClasses) {
      calls.add("validate(List)");
      super.validate(pojoClasses);
    }

    @Override
    public List<PojoClass> validate(String packageName, PojoClassFilter... filters) {
      calls.add("validate(String)");
      return super.validate(packageName, filters);
    }

    @Override
    public List<PojoClass> validateRecursively(String packageName, PojoClassFilter... filters) {
      calls.add("validateRecursively(String)");
      return super.validateRecursively(packageName, filters);
    }
  }

  private static class OneAtATimeValidator extends DefaultValidator {
    OneAtATimeValidator(Rule rule) {
      super(rules(rule), new ArrayList<Tester>());
    }

    @Override
    public void validate(PojoClass pojoClass) {
      super.validate(pojoClass);
    }

    @Override
    public void validate(List<PojoClass> pojoClasses) {
      for (PojoClass pojoClass : pojoClasses)
        validate(pojoClass);
    }
  }
}
