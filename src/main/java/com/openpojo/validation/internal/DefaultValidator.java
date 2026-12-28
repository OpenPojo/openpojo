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

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.filters.FilterChain;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.reflection.internal.runtime.JavaTypes;
import com.openpojo.reflection.internal.service.StrictPackageScan;
import com.openpojo.reflection.java.bytecode.asm.ASMException;
import com.openpojo.validation.Validator;
import com.openpojo.validation.Violations;
import com.openpojo.validation.exception.ValidationException;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.NoInaccessibleFieldsRule;
import com.openpojo.validation.test.Tester;

/**
 * Runs the rules and testers on the classes asked for. Each {@code validate} method runs on its own and calls no other
 * public method of this class, so a subclass may override any of them, and call {@code super}, without the others
 * passing through its override or calling back into it.
 * <br>
 * A package and filters that select no class fail naming the package; a run that validates none of its classes fails
 * once every class has been tried.
 *
 * @author oshoukry
 */
public class DefaultValidator implements Validator {
  private final List<Rule> rules = new LinkedList<Rule>();
  private final List<Tester> testers = new LinkedList<Tester>();
  private final boolean stopAtFirstViolation;

  public DefaultValidator(List<Rule> rules, List<Tester> testers) {
    this(rules, testers, false);
  }

  /**
   * @param rules
   *     The rules to evaluate.
   * @param testers
   *     The testers to run.
   * @param stopAtFirstViolation
   *     true to fail with the first violation, false to report every violation of a run in one error.
   */
  public DefaultValidator(List<Rule> rules, List<Tester> testers, boolean stopAtFirstViolation) {
    this.rules.addAll(rules);
    this.testers.addAll(testers);
    this.stopAtFirstViolation = stopAtFirstViolation;
  }

  public void validate(PojoClass pojoClass) {
    run(Collections.singletonList(pojoClass));
  }

  public void validate(List<PojoClass> pojoClasses) {
    run(pojoClasses);
  }

  public List<PojoClass> validate(String packageName, PojoClassFilter... filters) {
    List<PojoClass> pojoClasses = StrictPackageScan.of(packageName, filters);
    if (pojoClasses.isEmpty())
      throw ViolationReport.assertionError("No classes to validate in package [" + packageName + "]" + counted(filters)
          + ".");
    run(pojoClasses);
    return pojoClasses;
  }

  public List<PojoClass> validateRecursively(String packageName, PojoClassFilter... filters) {
    List<PojoClass> pojoClasses = StrictPackageScan.recursively(packageName, filters);
    if (pojoClasses.isEmpty())
      throw ViolationReport.assertionError("No classes to validate in package [" + packageName
          + "] and its sub-packages" + counted(filters) + ".");
    run(pojoClasses);
    return pojoClasses;
  }

  /**
   * Validates every class with every rule and tester, then fails with every violation and skip in one error. A run in
   * which no rule was evaluated and no tester ran on any class fails too: no classes, only classes that are skipped,
   * or no rule and no tester.
   */
  private void run(List<PojoClass> pojoClasses) {
    final ViolationReport report = new ViolationReport(stopAtFirstViolation);
    for (PojoClass pojoClass : pojoClasses)
      runOn(pojoClass, this.rules, this.testers, report);
    report.affirmNone();
    report.affirmSomeValidated();
  }

  private static void runOn(PojoClass pojoClass, List<Rule> rules, List<Tester> testers, ViolationReport report) {
    final Logger logger = LoggerFactory.getLogger(DefaultValidator.class);
    if (pojoClass.isSynthetic()) {
      logger.warn("Attempt to validate synthetic class=[{0}] ignored, consider using FilterSyntheticClasses filter "
          + "when calling PojoClassFactory", pojoClass.getClazz());
      report.skipped(pojoClass.getClazz().getName()
          + ": a synthetic class, not validated; leave it out with FilterSyntheticClasses.");
      return;
    }

    boolean inaccessibleFieldsFail = false;
    for (final Rule rule : rules)
      inaccessibleFieldsFail |= rule instanceof NoInaccessibleFieldsRule;
    for (final PojoField field : pojoClass.getPojoFields()) {
      if (!field.isAccessible() && !inaccessibleFieldsFail) {
        String inaccessible = Accessibility.inaccessibleMessage(pojoClass.getName() + "." + field.getName(),
            pojoClass.getClazz());
        logger.warn("{0} Validation skips it; add NoInaccessibleFieldsRule to fail instead.", inaccessible);
        report.skipped(inaccessible + " Validation skips it; add NoInaccessibleFieldsRule to fail instead.");
      }
    }

    final Violations violations = report.of(pojoClass);
    if (!rules.isEmpty())
      report.validated();
    for (final Rule rule : rules) {
      try {
        if (overridesOnlyTheMethodWithoutViolations(rule.getClass(), "evaluate"))
          rule.evaluate(pojoClass);
        else
          rule.evaluate(pojoClass, violations);
      } catch (Throwable failure) {
        violations.add(failure);
      }
    }

    if (testers.isEmpty())
      return;

    final boolean classOfAnEnumConstant = JavaTypes.isEnumConstantBody(pojoClass.getClazz());
    if (pojoClass.isInterface() || pojoClass.isEnum() || classOfAnEnumConstant) {
      logger.warn("Attempt to execute behavioural test on non-constructable class=[{0}] ignored", pojoClass.getClazz());
      report.skipped(pojoClass.getClazz().getName() + (classOfAnEnumConstant
          ? ": testers do not run on the class of an enum constant."
          : ": testers do not run on an interface or an enum."));
      return;
    }

    report.validated();
    report.randomValuesUsed();
    final String seedNamed = ViolationReport.seedAsBuilderCall(RandomSource.getSeed());
    final Violations seeded = withTheSeed(violations, seedNamed);
    for (final Tester tester : testers) {
      RandomSource.reseed(pojoClass.getClazz());
      try {
        if (overridesOnlyTheMethodWithoutViolations(tester.getClass(), "run"))
          tester.run(pojoClass);
        else
          tester.run(pojoClass, seeded);
      } catch (Throwable failure) {
        ASMException asmUnusable = ASMException.findIn(failure);
        if (asmUnusable != null && failure instanceof RuntimeException) {
          violations.add("Testers could not run on [" + pojoClass.getName() + "]. " + asmUnusable.getMessage()
              + ". To skip it instead, " + howToSkip(pojoClass));
          return;
        }
        violations.add(withTheSeed(failure, seedNamed));
      }
    }
  }

  /**
   * A subclass of a rule or tester that reports violations, which overrides only the method without them, keeps
   * being called through the method it overrides.
   */
  private static boolean overridesOnlyTheMethodWithoutViolations(Class<?> type, String name) {
    try {
      Class<?> without = type.getMethod(name, PojoClass.class).getDeclaringClass();
      Class<?> with = type.getMethod(name, PojoClass.class, Violations.class).getDeclaringClass();
      return without != with && with.isAssignableFrom(without);
    } catch (NoSuchMethodException unexpected) {
      return false;
    }
  }

  /**
   * Testers draw random values, so what they report names the seed, as the failures they throw do. The seed was read
   * on the thread that runs the validator, so a tester that reports from a thread it started names it too.
   */
  private static Violations withTheSeed(final Violations violations, final String seedNamed) {
    return new Violations() {
      public void add(String message) {
        boolean namesTheSeed = String.valueOf(message).contains(seedNamed);
        violations.add(namesTheSeed ? message : message + " (random values from " + seedNamed + ")");
      }

      public void add(Throwable failure) {
        violations.add(withTheSeed(failure, seedNamed));
      }
    };
  }

  /**
   * A failure whose message does not name the seed gets it as a suppressed note, which the stack trace prints, so an
   * exception from the class under test or a failure of your own tester can be repeated too.
   */
  private static <T extends Throwable> T withTheSeed(T failure, String seedNamed) {
    if (!String.valueOf(failure.getMessage()).contains(seedNamed)) {
      Throwable note = ValidationException.getInstance("Random values from " + seedNamed);
      note.setStackTrace(new StackTraceElement[0]);
      failure.addSuppressed(note);
    }
    return failure;
  }

  private static String howToSkip(PojoClass pojoClass) {
    if (pojoClass.isAbstract())
      return "leave abstract classes out with FilterNonConcrete.";
    return "register a RandomGenerator for that type with RandomFactory.addRandomGenerator, or leave ["
        + pojoClass.getName() + "] out of validation.";
  }

  private static String counted(PojoClassFilter[] filters) {
    int applied = new FilterChain(filters).size();
    if (applied == 0)
      return "";
    return " with " + applied + (applied == 1 ? " filter" : " filters");
  }
}
