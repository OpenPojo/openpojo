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

package com.openpojo.utils.modulepath.depot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.utils.modulepath.depot.model.Crate;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;

/**
 * The program of the depot's test folder: scans and validates the package of {@link Crate}, alone and with the
 * packages under it, scans its own package, which the depot's main code does not have, and prints one line for each,
 * so the JVM that started it can read what a package run found where it ran.
 */
public final class Checks {
  public static final String ROW = "ROW ";
  public static final String SEPARATOR = " | ";
  public static final String SCAN = "getPojoClasses";
  public static final String RECURSIVE_SCAN = "getPojoClassesRecursively";
  public static final String VALIDATION = "validate, the classes named Check left out";
  public static final String RECURSIVE_VALIDATION = "validateRecursively, the classes named Check left out";
  public static final String OWN_PACKAGE_SCAN = "getPojoClasses, the program's own package";
  public static final String MODEL_PACKAGE = Crate.class.getPackage().getName();

  private Checks() {
  }

  public static void main(String[] args) {
    System.out.println(ROW + SCAN + SEPARATOR + scan(MODEL_PACKAGE, false));
    System.out.println(ROW + RECURSIVE_SCAN + SEPARATOR + scan(MODEL_PACKAGE, true));
    System.out.println(ROW + VALIDATION + SEPARATOR + validate(false));
    System.out.println(ROW + RECURSIVE_VALIDATION + SEPARATOR + validate(true));
    System.out.println(ROW + OWN_PACKAGE_SCAN + SEPARATOR + scan(Checks.class.getPackage().getName(), false));
  }

  private static String scan(String packageName, boolean recursively) {
    try {
      return names(recursively ? PojoClassFactory.getPojoClassesRecursively(packageName)
          : PojoClassFactory.getPojoClasses(packageName));
    } catch (Throwable failure) {
      return inOneLine(failure);
    }
  }

  private static String validate(boolean recursively) {
    PojoClassFilter notACheck = pojoClass -> !pojoClass.getName().endsWith("Check");
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .build();
    try {
      return names(recursively ? validator.validateRecursively(MODEL_PACKAGE, notACheck)
          : validator.validate(MODEL_PACKAGE, notACheck));
    } catch (Throwable failure) {
      return inOneLine(failure);
    }
  }

  /**
   * @return the simple names of the classes, sorted and separated by a comma.
   */
  private static String names(List<PojoClass> pojoClasses) {
    List<String> names = new ArrayList<String>();
    for (PojoClass pojoClass : pojoClasses)
      names.add(pojoClass.getClazz().getSimpleName());
    Collections.sort(names);
    return names.toString();
  }

  private static String inOneLine(Throwable failure) {
    return String.valueOf(failure).replace('\r', ' ').replace('\n', ' ');
  }
}
