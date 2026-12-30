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

package com.openpojo.validation.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.Violations;
import com.openpojo.validation.exception.ValidationException;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;

/**
 * Collects the violations and skips of a validation run, then fails with all of them in one error. A run with a single
 * violation fails with that violation as it is, with anything skipped attached as a suppressed note. The same failure
 * twice on one class, such as two testers that cannot construct it, is reported once: the same message, thrown from the
 * same place.
 * <br>
 * This class is internal to OpenPojo and may change: report through {@link Violations}, and run one rule or tester with
 * {@link Violations#evaluate(Rule, PojoClass)} or {@link Violations#run(Tester, PojoClass)}.
 */
public final class ViolationReport {
  private final Map<String, List<Violation>> byClass = new LinkedHashMap<String, List<Violation>>();
  private final List<String> skipped = new ArrayList<String>();
  private final boolean stopAtFirstViolation;
  private boolean randomValuesUsed;
  private boolean validated;
  private boolean stopped;
  private int count;

  private ViolationReport() {
    this(false);
  }

  /**
   * @param stopAtFirstViolation
   *     true to fail with the first violation as soon as it is reported, false to collect every violation.
   */
  public ViolationReport(boolean stopAtFirstViolation) {
    this.stopAtFirstViolation = stopAtFirstViolation;
  }

  /**
   * Evaluate a rule through {@link Rule#evaluate(PojoClass, Violations)}, then fail with every violation it reported.
   *
   * @param rule
   *     the rule, which must override {@link Rule#evaluate(PojoClass, Violations)}.
   * @param pojoClass
   *     the class to evaluate.
   */
  public static void evaluate(Rule rule, PojoClass pojoClass) {
    requireOverride(rule, Rule.class, "evaluate");
    ViolationReport report = new ViolationReport();
    Violations violations = report.of(pojoClass);
    try {
      rule.evaluate(pojoClass, violations);
    } catch (Throwable failure) {
      violations.add(failure);
    }
    report.affirmNone();
  }

  /**
   * Run a tester through {@link Tester#run(PojoClass, Violations)}, then fail with every violation it reported.
   *
   * @param tester
   *     the tester, which must override {@link Tester#run(PojoClass, Violations)}.
   * @param pojoClass
   *     the class to test.
   */
  public static void run(Tester tester, PojoClass pojoClass) {
    requireOverride(tester, Tester.class, "run");
    ViolationReport report = new ViolationReport();
    Violations violations = report.of(pojoClass);
    try {
      tester.run(pojoClass, violations);
    } catch (Throwable failure) {
      violations.add(failure);
    }
    report.affirmNone();
  }

  /**
   * Without the override the default method calls back into the method that called here, which never ends.
   */
  private static void requireOverride(Object implementation, Class<?> type, String name) {
    try {
      if (implementation.getClass().getMethod(name, PojoClass.class, Violations.class).getDeclaringClass() == type)
        throw ValidationException.getInstance(implementation.getClass().getName() + " implements " + name
            + "(PojoClass) with Violations." + name + "(this, pojoClass), so it must override " + name
            + "(PojoClass, Violations) to report its violations.");
    } catch (NoSuchMethodException unexpected) {
      throw ValidationException.getInstance(unexpected.getMessage(), unexpected);
    }
  }

  /**
   * @param pojoClass
   *     the class being validated.
   * @return where violations of that class are reported. A failure that is, or was caused by, a
   *     {@link VirtualMachineError} other than {@link StackOverflowError}, such as {@link OutOfMemoryError}, stops the
   *     run instead: that error is thrown at once. A report that stops at the first violation throws it from here, and
   *     throws it again when it is added back after being caught.
   */
  public Violations of(final PojoClass pojoClass) {
    return new Violations() {
      public void add(String message) {
        record(pojoClass, new Violation(message, null));
      }

      public void add(Throwable failure) {
        if (stopped)
          ViolationReport.<RuntimeException>rethrow(failure);
        VirtualMachineError fatal = fatalErrorIn(failure);
        if (fatal != null)
          throw fatal;
        record(pojoClass, new Violation(describe(failure), failure));
      }
    };
  }

  /**
   * @param what
   *     what was not validated, and why.
   */
  public void skipped(String what) {
    skipped.add(what);
  }

  /**
   * Name the seed in the report, because testers drew random values.
   */
  public void randomValuesUsed() {
    randomValuesUsed = true;
  }

  /**
   * Fail if any violation was reported: with that violation as it is when it is the only one, carrying anything
   * skipped as a suppressed note; otherwise with one {@link AssertionError} listing every violation and skip, which
   * carries each caught failure as a suppressed exception.
   */
  public void affirmNone() {
    if (count == 0)
      return;
    if (count == 1)
      failWith(byClass.values().iterator().next().get(0));
    AssertionError report = assertionError(text());
    for (List<Violation> violations : byClass.values())
      for (Violation violation : violations)
        if (violation.failure != null)
          report.addSuppressed(violation.failure);
    throw report;
  }

  /**
   * A rule is evaluated or a tester runs on a class of this run.
   */
  public void validated() {
    validated = true;
  }

  /**
   * Fail if no rule was evaluated and no tester ran on any class, listing anything skipped.
   */
  public void affirmSomeValidated() {
    if (!validated)
      throw assertionError("No classes were validated." + (skipped.isEmpty() ? "" : skippedText()));
  }

  private void record(PojoClass pojoClass, Violation violation) {
    String className = pojoClass.getClazz().getName();
    List<Violation> violations = byClass.get(className);
    if (violations == null) {
      violations = new ArrayList<Violation>();
      byClass.put(className, violations);
    }
    for (Violation reported : violations)
      if (reported.isTheSameAs(violation))
        return;
    violations.add(violation);
    count++;
    if (stopAtFirstViolation) {
      stopped = true;
      failWith(violation);
    }
  }

  /**
   * @param seed
   *     The seed random values came from.
   * @return how a failure names the seed: the builder call that gives a validator that seed, written as Java reads a
   * {@code long}, such as {@code ValidatorBuilder.withSeed(42L)}.
   */
  public static String seedAsBuilderCall(long seed) {
    return "ValidatorBuilder.withSeed(" + seed + "L)";
  }

  private String text() {
    StringBuilder text = new StringBuilder();
    text.append(count).append(count == 1 ? " violation in " : " violations in ").append(byClass.size())
        .append(byClass.size() == 1 ? " class" : " classes");
    if (!skipped.isEmpty())
      text.append("; ").append(skipped.size()).append(" skipped");
    text.append(':');
    for (Map.Entry<String, List<Violation>> entry : byClass.entrySet()) {
      text.append('\n').append(entry.getKey());
      for (Violation violation : entry.getValue())
        text.append("\n  - ").append(violation.message.replace("\n", "\n    "));
    }
    if (!skipped.isEmpty())
      text.append('\n').append(skippedText());
    if (randomValuesUsed)
      text.append("\n\nRandom values from ").append(seedAsBuilderCall(RandomSource.getSeed())).append('.');
    return text.toString();
  }

  private void failWith(Violation violation) {
    Throwable failure = violation.failure != null ? violation.failure : assertionError(violation.message);
    if (!skipped.isEmpty()) {
      Throwable note = ValidationException.getInstance(skippedText().substring(1));
      note.setStackTrace(new StackTraceElement[0]);
      failure.addSuppressed(note);
    }
    ViolationReport.<RuntimeException>rethrow(failure);
  }

  private String skippedText() {
    StringBuilder text = new StringBuilder("\nSkipped:");
    for (String what : skipped)
      text.append("\n  - ").append(what);
    return text.toString();
  }

  /**
   * @return the error the active affirmation fails with for that message, to throw.
   */
  static AssertionError assertionError(String message) {
    try {
      Affirm.fail(message);
    } catch (AssertionError failure) {
      return failure;
    }
    return new AssertionError(message);
  }

  @SuppressWarnings("unchecked")
  private static <T extends Throwable> void rethrow(Throwable failure) throws T {
    throw (T) failure;
  }

  /**
   * @return the {@link VirtualMachineError} other than {@link StackOverflowError} that the failure is or was caused by,
   *     however deeply it is wrapped; null if there is none.
   */
  private static VirtualMachineError fatalErrorIn(Throwable failure) {
    for (Throwable cause : causeChain(failure))
      if (cause instanceof VirtualMachineError && !(cause instanceof StackOverflowError))
        return (VirtualMachineError) cause;
    return null;
  }

  /**
   * The failure as it reads, followed by its root cause when that is not already part of it: neither in its text nor
   * its message copied, as a wrapper made with {@code getInstance(cause.getMessage(), cause)} has it.
   *
   * @param failure
   *     what was thrown.
   * @return the text a report or a log line gives for it.
   */
  public static String describe(Throwable failure) {
    if (failure instanceof AssertionError && failure.getMessage() != null)
      return failure.getMessage();
    String text = failure.toString();
    List<Throwable> chain = causeChain(failure);
    Throwable root = chain.get(chain.size() - 1);
    if (text.contains(root.toString()) || (root.getMessage() != null && root.getMessage().equals(failure.getMessage())))
      return text;
    return text + ", caused by " + root;
  }

  /**
   * @return the failure, then its cause, and so on, stopping before a cause seen already.
   */
  private static List<Throwable> causeChain(Throwable failure) {
    Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
    List<Throwable> chain = new ArrayList<Throwable>();
    for (Throwable cause = failure; cause != null && seen.add(cause); cause = cause.getCause())
      chain.add(cause);
    return chain;
  }

  private static final class Violation {
    private final String message;
    private final Throwable failure;

    private Violation(String message, Throwable failure) {
      this.message = String.valueOf(message);
      this.failure = failure;
    }

    private boolean isTheSameAs(Violation other) {
      if (!message.equals(other.message) || (failure == null) != (other.failure == null))
        return false;
      return failure == null || Arrays.equals(throwSite(failure), throwSite(other.failure));
    }

    private static StackTraceElement[] throwSite(Throwable failure) {
      StackTraceElement[] trace = failure.getStackTrace();
      return trace.length == 0 ? trace : new StackTraceElement[] { trace[0] };
    }
  }
}
