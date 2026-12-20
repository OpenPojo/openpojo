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

package com.openpojo.validation;

import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.internal.ViolationReport;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;

/**
 * Where a {@link Rule} or a {@link Tester} reports each violation it finds, so that a validation run reports every
 * violation in one error instead of stopping at the first.
 * <br>
 * The validator passes one to {@link Rule#evaluate(PojoClass, Violations)} and
 * {@link Tester#run(PojoClass, Violations)}. A rule that reports through it implements its {@link Rule#evaluate(PojoClass)} as
 * {@code Violations.evaluate(this, pojoClass)}, and a tester its {@link Tester#run(PojoClass)} as
 * {@code Violations.run(this, pojoClass)}, so a direct call also reports every violation.
 */
public interface Violations {

  /**
   * Report a violation.
   *
   * @param message
   *     what is wrong, naming the class or field.
   */
  void add(String message);

  /**
   * Report a failure you caught, such as the {@link AssertionError} of an {@code Affirm} call, keeping its type and
   * stack trace.
   *
   * @param failure
   *     the failure.
   */
  void add(Throwable failure);

  /**
   * Evaluate a rule on a class through {@link Rule#evaluate(PojoClass, Violations)}, then fail with every violation it
   * reported. Implement {@link Rule#evaluate(PojoClass)} with this only in a rule that overrides
   * {@link Rule#evaluate(PojoClass, Violations)}; a rule that does not is refused with a
   * {@link com.openpojo.validation.exception.ValidationException}.
   *
   * @param rule
   *     the rule.
   * @param pojoClass
   *     the class to evaluate.
   */
  static void evaluate(Rule rule, PojoClass pojoClass) {
    ViolationReport.evaluate(rule, pojoClass);
  }

  /**
   * Run a tester on a class through {@link Tester#run(PojoClass, Violations)}, then fail with every violation it
   * reported. Implement {@link Tester#run(PojoClass)} with this only in a tester that overrides
   * {@link Tester#run(PojoClass, Violations)}; a tester that does not is refused with a
   * {@link com.openpojo.validation.exception.ValidationException}.
   *
   * @param tester
   *     the tester.
   * @param pojoClass
   *     the class to test.
   */
  static void run(Tester tester, PojoClass pojoClass) {
    ViolationReport.run(tester, pojoClass);
  }
}
