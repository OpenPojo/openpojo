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

package com.openpojo.validation.utils;

import java.util.Collections;
import java.util.List;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.reflection.java.bytecode.asm.ASMException;
import com.openpojo.validation.Violations;
import com.openpojo.validation.exception.ValidationException;
import com.openpojo.validation.internal.DefaultValidator;
import com.openpojo.validation.internal.ViolationReport;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.NoInaccessibleFieldsRule;
import com.openpojo.validation.test.Tester;

/**
 * This Validation helper utility class will carry the collection of common
 * tasks performed by various validation tasks.
 *
 * @author oshoukry
 */
public final class ValidationHelper {

  /**
   * Return true if the PojoField is marked as static and is final.
   *
   * @param fieldEntry
   *     The field to test.
   * @return True if the field was declared static final, false otherwise.
   */
  public static boolean isStaticFinal(final PojoField fieldEntry) {
    return fieldEntry.isFinal() && fieldEntry.isStatic();
  }

  /**
   * This helper method is responsible for creating an instance of a PojoClass.
   * This method will favor the most basic constructor in terms of parameters.
   * <br>
   * Example: if you have two constructors one with no parameters and one with some parameters
   * This method will invoke the one without parameters.
   * A constructor that takes the class itself, such as a copy constructor, is used only when no other can be called:
   * {@link InstanceFactory#getLeastCompleteInstance(PojoClass)} gives the order.
   *
   * @param pojoClass
   *     The class to instantiate.
   * @return An Instance of the class.
   */
  public static Object getBasicInstance(final PojoClass pojoClass) {
    return InstanceFactory.getLeastCompleteInstance(pojoClass);
  }

  /**
   * This helper method is responsible for creating an instance of a PojoClass.
   * This method will favor the most complete constructor in terms of parameters.
   * <br>
   * Example: if you have two constructors one with no parameters and one with some parameters
   * This method will invoke the one with some parameters.
   *
   * @param pojoClass
   *     The class to instantiate.
   * @return An Instance of the class.
   */
  public static Object getMostCompleteInstance(final PojoClass pojoClass) {
    return InstanceFactory.getMostCompleteInstance(pojoClass);
  }

  /**
   * Validate a class with every rule and tester, then fail with every violation and skip in one error. A run in which
   * no rule was evaluated and no tester ran fails too.
   *
   * @param pojoClass
   *     The class to validate.
   * @param rules
   *     The rules to evaluate.
   * @param testers
   *     The testers to run.
   */
  public static void runValidation(PojoClass pojoClass, List<Rule> rules, List<Tester> testers) {
    runValidation(Collections.singletonList(pojoClass), rules, testers, false);
  }

  /**
   * Validate every class with every rule and tester, then fail with every violation and skip in one error. A run in
   * which no rule was evaluated and no tester ran on any class fails too: no classes, only classes that are skipped,
   * or no rule and no tester.
   *
   * @param pojoClasses
   *     The classes to validate.
   * @param rules
   *     The rules to evaluate.
   * @param testers
   *     The testers to run.
   * @param stopAtFirstViolation
   *     Fail as soon as the first violation is reported, and run nothing after it.
   */
  public static void runValidation(List<PojoClass> pojoClasses, List<Rule> rules, List<Tester> testers,
                                   boolean stopAtFirstViolation) {
    final ViolationReport report = new ViolationReport(stopAtFirstViolation);
    for (PojoClass pojoClass : pojoClasses)
      validate(pojoClass, rules, testers, report);
    report.affirmNone();
    report.affirmSomeValidated();
  }

  private static void validate(PojoClass pojoClass, List<Rule> rules, List<Tester> testers, ViolationReport report) {
    final Logger logger = LoggerFactory.getLogger(DefaultValidator.class);
    if (pojoClass.isSynthetic()) {
      logger.warn("Attempt to validate synthetic class=[{0}] ignored, consider using FilterSyntheticClasses filter when " +
          "calling PojoClassFactory", pojoClass.getClazz());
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

    if ((pojoClass.isInterface() || pojoClass.isEnum()) && testers.size() > 0) {
      logger.warn("Attempt to execute behavioural test on non-constructable class=[{0}] ignored", pojoClass.getClazz());
      report.skipped(pojoClass.getClazz().getName() + ": testers do not run on an interface or an enum.");
      return;
    }

    if (testers.isEmpty())
      return;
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

  private ValidationHelper() {
    throw new UnsupportedOperationException(ValidationHelper.class.getName() +  " should not be constructed!");
  }
}
