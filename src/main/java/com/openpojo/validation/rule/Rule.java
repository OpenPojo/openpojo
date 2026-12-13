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

package com.openpojo.validation.rule;

import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.Violations;

/**
 * This interface is to be implemented by all Rule.
 * Rules should check for structural concerns on a Pojo (i.e. public fields, nested classes, etc).
 *
 * @author oshoukry
 */
public interface Rule {
  /**
   * @param pojoClass
   *     The PojoClass to evaluate that rule on.
   */
  void evaluate(PojoClass pojoClass);

  /**
   * Evaluate the rule, reporting each violation to {@code violations}; the validator calls this method. The default
   * calls {@link #evaluate(PojoClass)}, so a rule that implements only that still works and reports its first
   * violation. A rule that can find several overrides this method and implements {@link #evaluate(PojoClass)} as
   * {@code Violations.evaluate(this, pojoClass)}.
   *
   * @param pojoClass
   *     The PojoClass to evaluate that rule on.
   * @param violations
   *     Where to report each violation.
   */
  default void evaluate(PojoClass pojoClass, Violations violations) {
    evaluate(pojoClass);
  }
}
