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

package com.openpojo.validation.test.impl;

import java.util.function.Supplier;

import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.internal.impl.AccessorSearch;
import com.openpojo.registry.internal.ScopedConfiguration;
import com.openpojo.validation.internal.Affirm;

/**
 * What GetterTester and SetterTester add to the failure of an accessor named after its field, as size() beside size.
 * Such a method is taken as the accessor without get, is or set, so it may be no accessor at all, as a size() that
 * counts a list's items: the hint says why it was tested and what to do if it is not one.
 * An accessor named with get, is, set or a validator's prefix gets no hint. Its name says which field it is for, so
 * its failure is a defect in it, and the bytecode check would pass over it and hide the defect.
 * A failure also carries what the tester says happened, as what a setter did, before any hint.
 */
enum AccessorHint {
  GETTER("getter", "read", "get", "()") {
    PojoMethod accessorOf(PojoField fieldEntry) {
      return fieldEntry.getGetter();
    }

    boolean isNamedAfterTheField(PojoField fieldEntry) {
      return AccessorSearch.isGetterNamedAfterTheField(fieldEntry);
    }

    PojoMethod passedOverByBytecode(PojoField fieldEntry) {
      return AccessorSearch.getterPassedOverByBytecode(fieldEntry);
    }

    String whoReportsAFieldWithoutOne(PojoField fieldEntry) {
      return fieldEntry.isStatic() && fieldEntry.isFinal()
          ? "which no rule reports for a static final field"
          : "which only GetterMustExistRule reports";
    }
  },
  SETTER("setter", "write", "set", "(..)") {
    PojoMethod accessorOf(PojoField fieldEntry) {
      return fieldEntry.getSetter();
    }

    boolean isNamedAfterTheField(PojoField fieldEntry) {
      return AccessorSearch.isSetterNamedAfterTheField(fieldEntry);
    }

    PojoMethod passedOverByBytecode(PojoField fieldEntry) {
      return AccessorSearch.setterPassedOverByBytecode(fieldEntry);
    }

    String whoReportsAFieldWithoutOne(PojoField fieldEntry) {
      return "which only SetterMustExistRule reports";
    }
  };

  /**
   * Marks the log line and the failure of the second value tested on an instance, where an accessor that holds for
   * its first value only fails: a setter that adds to its field, a getter that returns what it kept from the first
   * call. A setter that may be called once is given its second value on a fresh instance and passes, unless its field
   * is static.
   * It follows the field in the message, before any hint.
   */
  static final String SECOND_ON_THE_SAME_INSTANCE = ", the second value tested on the same instance";

  private static final Supplier<String> NOTHING = () -> "";

  private final String accessor;
  private final String use;
  private final String prefix;
  private final String parameters;

  AccessorHint(String accessor, String use, String prefix, String parameters) {
    this.accessor = accessor;
    this.use = use;
    this.prefix = prefix;
    this.parameters = parameters;
  }

  abstract PojoMethod accessorOf(PojoField fieldEntry);

  abstract boolean isNamedAfterTheField(PojoField fieldEntry);

  abstract PojoMethod passedOverByBytecode(PojoField fieldEntry);

  /**
   * @return which rule reports the field when the bytecode check leaves it without this accessor. GetterMustExistRule
   * asks no static final field for a getter. SetterMustExistRule asks no final field for a setter, but a final field
   * has no setter named after it either.
   */
  abstract String whoReportsAFieldWithoutOne(PojoField fieldEntry);

  /**
   * Affirms the values are equal, with nothing to say of a failure but the hint.
   */
  void affirmEquals(String message, PojoField fieldEntry, Object expected, Object actual) {
    affirmEquals(message, fieldEntry, expected, actual, NOTHING);
  }

  /**
   * Affirms the values are equal. What happened and the hint are worked out only when they differ, and follow the
   * message in that order; if either cannot be worked out, the failure is left as it is.
   */
  void affirmEquals(String message, PojoField fieldEntry, Object expected, Object actual,
                    Supplier<String> whatHappened) {
    try {
      Affirm.affirmEquals(SeededMessage.of(message), expected, actual);
    } catch (AssertionError failure) {
      final String hint;
      try {
        hint = whatHappened.get() + hint(fieldEntry);
      } catch (RuntimeException cannotTell) {
        throw failure;
      }
      // The values differ, so this compare fails again, now with the hint in its message; the first compare left the
      // hint out to keep it from being worked out for a value that passes.
      Affirm.affirmEquals(SeededMessage.of(message + hint), expected, actual);
      throw failure;
    }
  }

  String hint(PojoField fieldEntry) {
    if (fieldEntry.getDeclaringPojoClass().isRecord())
      return "";
    if (!isNamedAfterTheField(fieldEntry))
      return "";
    final String name = accessorOf(fieldEntry).getName();
    final String prefixed = prefix + Character.toUpperCase(name.charAt(0)) + name.substring(1) + parameters;
    if (!ScopedConfiguration.currentlyChecksAccessorsByBytecode())
      return ". [" + name + parameters + "] is named after the field, so it was taken as its " + accessor + ": if it"
          + " is not, add " + prefixed + ", or validate with ValidatorBuilder.withAccessorsCheckedByBytecode() (it"
          + " needs ASM 9, org.ow2.asm:asm), which passes over a " + accessor + " that never " + use + "s its field; a "
          + accessor + " it passes over leaves the field without one, " + whoReportsAFieldWithoutOne(fieldEntry);
    final PojoMethod passedOver = passedOverByBytecode(fieldEntry);
    final String taken = ". [" + name + parameters + "] is named after the field and its bytecode may " + use + " it,"
        + " so it was taken as its " + accessor;
    if (passedOver != null)
      return taken + "; [" + passedOver.getName() + parameters + "] was passed over: it never " + use + "s the field";
    return taken + ": if it is not, add " + prefixed;
  }
}
