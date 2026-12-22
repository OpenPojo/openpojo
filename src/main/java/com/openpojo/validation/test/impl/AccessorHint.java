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

package com.openpojo.validation.test.impl;

import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.internal.impl.AccessorSearch;
import com.openpojo.registry.internal.ScopedConfiguration;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.utils.ValidationHelper;

/**
 * Why GetterTester or SetterTester may have tested a method that is not the field's accessor, and what to do about it.
 * An accessor that never reads or writes its field, size() or getSize() that counts a list's items, setSize(int) that
 * trims it, is taken unless the validator checks accessors by bytecode. A method named after the field is taken even
 * without get, is or set.
 */
enum AccessorHint {
  GETTER("getter", "read", "get", "()", "GetterMustExistRule", "static final") {
    PojoMethod accessorOf(PojoField fieldEntry) {
      return fieldEntry.getGetter();
    }

    boolean isNamedAfterTheField(PojoField fieldEntry) {
      return AccessorSearch.isGetterNamedAfterTheField(fieldEntry);
    }

    PojoMethod passedOverByBytecode(PojoField fieldEntry) {
      return AccessorSearch.getterPassedOverByBytecode(fieldEntry);
    }

    boolean mustExistRuleSkips(PojoField fieldEntry) {
      return ValidationHelper.isStaticFinal(fieldEntry);
    }
  },
  SETTER("setter", "write", "set", "(..)", "SetterMustExistRule", "final") {
    PojoMethod accessorOf(PojoField fieldEntry) {
      return fieldEntry.getSetter();
    }

    boolean isNamedAfterTheField(PojoField fieldEntry) {
      return AccessorSearch.isSetterNamedAfterTheField(fieldEntry);
    }

    PojoMethod passedOverByBytecode(PojoField fieldEntry) {
      return AccessorSearch.setterPassedOverByBytecode(fieldEntry);
    }

    boolean mustExistRuleSkips(PojoField fieldEntry) {
      return fieldEntry.isFinal();
    }
  };

  /**
   * Marks the log line and the failure of the second value tested on an instance, where an accessor that holds for
   * one call only fails: a setter that may be called once, a getter that returns what it kept from the first call.
   * It follows the field in the message, before any hint.
   */
  static final String SECOND_ON_THE_SAME_INSTANCE = ", the second value tested on the same instance";

  private final String accessor;
  private final String use;
  private final String prefix;
  private final String parameters;
  private final String mustExistRule;
  private final String fieldsTheRuleSkips;

  AccessorHint(String accessor, String use, String prefix, String parameters, String mustExistRule,
               String fieldsTheRuleSkips) {
    this.accessor = accessor;
    this.use = use;
    this.prefix = prefix;
    this.parameters = parameters;
    this.mustExistRule = mustExistRule;
    this.fieldsTheRuleSkips = fieldsTheRuleSkips;
  }

  abstract PojoMethod accessorOf(PojoField fieldEntry);

  abstract boolean isNamedAfterTheField(PojoField fieldEntry);

  abstract PojoMethod passedOverByBytecode(PojoField fieldEntry);

  /**
   * @return true when GetterMustExistRule or SetterMustExistRule does not ask the field for an accessor: a static final
   * field for a getter, a final field for a setter.
   */
  abstract boolean mustExistRuleSkips(PojoField fieldEntry);

  /**
   * Affirms the values are equal. The hint is worked out only when they differ, and a hint that cannot be worked out
   * leaves the failure as it is.
   */
  void affirmEquals(String message, PojoField fieldEntry, Object expected, Object actual) {
    try {
      Affirm.affirmEquals(SeededMessage.of(message), expected, actual);
    } catch (AssertionError failure) {
      final String hint;
      try {
        hint = hint(fieldEntry);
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
    final String name = accessorOf(fieldEntry).getName();
    final boolean checkedByBytecode = ScopedConfiguration.currentlyChecksAccessorsByBytecode();
    final String option = "validate with ValidatorBuilder.withAccessorsCheckedByBytecode() (it needs ASM 9,"
        + " org.ow2.asm:asm), which passes over a " + accessor + " that never " + use + "s its field; a " + accessor
        + " it passes over leaves the field without one, " + (mustExistRuleSkips(fieldEntry)
        ? "which no rule reports for a " + fieldsTheRuleSkips + " field"
        : "which only " + mustExistRule + " reports");
    if (!isNamedAfterTheField(fieldEntry))
      return checkedByBytecode ? "" : ". If [" + name + parameters + "] is not the " + accessor + " of field ["
          + fieldEntry.getName() + "], " + option;
    final String prefixed = prefix + Character.toUpperCase(name.charAt(0)) + name.substring(1) + parameters;
    if (!checkedByBytecode)
      return ". [" + name + parameters + "] is named after the field, so it was taken as its " + accessor + ": if it"
          + " is not, add " + prefixed + ", or " + option;
    final PojoMethod passedOver = passedOverByBytecode(fieldEntry);
    final String taken = ". [" + name + parameters + "] is named after the field and its bytecode may " + use + " it,"
        + " so it was taken as its " + accessor;
    if (passedOver != null)
      return taken + "; [" + passedOver.getName() + parameters + "] was passed over: it never " + use + "s the field";
    return taken + ": if it is not, add " + prefixed;
  }
}
