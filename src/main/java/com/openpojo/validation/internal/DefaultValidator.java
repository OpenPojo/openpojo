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

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.filters.FilterChain;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.utils.ValidationHelper;

/**
 * Runs the rules and testers on the classes asked for. Each {@code validate} method runs on its own and calls no other
 * public method of this class, so a subclass may override any of them, and call {@code super}, without the others
 * passing through its override or calling back into it.
 * <br>
 * A package and filters that select no class fail here, naming the package; a run that validates none of its classes
 * fails in {@link ValidationHelper#runValidation(List, List, List, boolean)}.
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
    List<PojoClass> pojoClasses = PojoClassFactory.getPojoClasses(packageName, filters);
    if (pojoClasses.isEmpty())
      throw ViolationReport.assertionError("No classes to validate in package [" + packageName + "]" + counted(filters)
          + ".");
    run(pojoClasses);
    return pojoClasses;
  }

  public List<PojoClass> validateRecursively(String packageName, PojoClassFilter... filters) {
    List<PojoClass> pojoClasses = PojoClassFactory.getPojoClassesRecursively(packageName, filters);
    if (pojoClasses.isEmpty())
      throw ViolationReport.assertionError("No classes to validate in package [" + packageName
          + "] and its sub-packages" + counted(filters) + ".");
    run(pojoClasses);
    return pojoClasses;
  }

  private void run(List<PojoClass> pojoClasses) {
    ValidationHelper.runValidation(pojoClasses, this.rules, this.testers, stopAtFirstViolation);
  }

  private static String counted(PojoClassFilter[] filters) {
    int applied = new FilterChain(filters).size();
    if (applied == 0)
      return "";
    return " with " + applied + (applied == 1 ? " filter" : " filters");
  }
}
