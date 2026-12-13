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

package com.openpojo.validation.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.Violations;
import com.openpojo.validation.affirm.Affirm;

/**
 * Collects the violations and skips of a validation run, then fails with all of them in one error. A run with a single
 * violation and nothing skipped fails with that violation as it is. The same message twice on one class, such as two
 * testers that cannot construct it, is reported once.
 */
public final class ViolationReport {
  private final Map<String, List<Violation>> byClass = new LinkedHashMap<String, List<Violation>>();
  private final List<String> skipped = new ArrayList<String>();
  private boolean randomValuesUsed;
  private int count;

  /**
   * @param pojoClass
   *     the class being validated.
   * @return where violations of that class are reported.
   */
  public Violations of(final PojoClass pojoClass) {
    return new Violations() {
      public void add(String message) {
        record(pojoClass, new Violation(message, null));
      }

      public void add(Throwable failure) {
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
   * Fail if any violation was reported: with that violation as it is when it is the only one and nothing was skipped,
   * otherwise with one {@link AssertionError} listing every violation and skip, which carries each caught failure as a
   * suppressed exception.
   */
  public void affirmNone() {
    if (count == 0)
      return;
    if (count == 1 && skipped.isEmpty())
      failWith(byClass.values().iterator().next().get(0));
    AssertionError report = assertionError(text());
    for (List<Violation> violations : byClass.values())
      for (Violation violation : violations)
        if (violation.failure != null)
          report.addSuppressed(violation.failure);
    throw report;
  }

  private void record(PojoClass pojoClass, Violation violation) {
    String className = pojoClass.getClazz().getName();
    List<Violation> violations = byClass.get(className);
    if (violations == null) {
      violations = new ArrayList<Violation>();
      byClass.put(className, violations);
    }
    for (Violation reported : violations)
      if (reported.message.equals(violation.message))
        return;
    violations.add(violation);
    count++;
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
    if (!skipped.isEmpty()) {
      text.append("\n\nSkipped:");
      for (String what : skipped)
        text.append("\n  - ").append(what);
    }
    if (randomValuesUsed)
      text.append("\n\nRandom values from ").append(RandomSource.getRerunFlag()).append('.');
    return text.toString();
  }

  private static void failWith(Violation violation) {
    if (violation.failure != null)
      ViolationReport.<RuntimeException>rethrow(violation.failure);
    throw assertionError(violation.message);
  }

  private static AssertionError assertionError(String message) {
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

  private static String describe(Throwable failure) {
    if (failure instanceof AssertionError && failure.getMessage() != null)
      return failure.getMessage();
    return failure.toString();
  }

  private static final class Violation {
    private final String message;
    private final Throwable failure;

    private Violation(String message, Throwable failure) {
      this.message = String.valueOf(message);
      this.failure = failure;
    }
  }
}
