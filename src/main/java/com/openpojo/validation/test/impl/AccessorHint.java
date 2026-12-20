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
import com.openpojo.reflection.impl.PojoMethodFactory;
import com.openpojo.registry.ScopedConfiguration;
import com.openpojo.validation.affirm.Affirm;

/**
 * Why GetterTester or SetterTester may have tested a method that is not the field's accessor, and what to do about it.
 * An accessor that never reads or writes its field, size() or getSize() that counts a list's items, setSize(int) that
 * trims it, is taken unless the validator checks accessors by bytecode. A method named after the field is taken even
 * without get, is or set.
 */
enum AccessorHint {
  GETTER("getter", "reads", "get", "()", "GetterMustExistRule") {
    PojoMethod accessorOf(PojoField fieldEntry) {
      return fieldEntry.getGetter();
    }

    boolean isNamedAfterTheField(PojoField fieldEntry) {
      return PojoMethodFactory.isGetterNamedAfterTheField(fieldEntry);
    }

    PojoMethod passedOverByBytecode(PojoField fieldEntry) {
      return PojoMethodFactory.getterPassedOverByBytecode(fieldEntry);
    }
  },
  SETTER("setter", "writes", "set", "(..)", "SetterMustExistRule") {
    PojoMethod accessorOf(PojoField fieldEntry) {
      return fieldEntry.getSetter();
    }

    boolean isNamedAfterTheField(PojoField fieldEntry) {
      return PojoMethodFactory.isSetterNamedAfterTheField(fieldEntry);
    }

    PojoMethod passedOverByBytecode(PojoField fieldEntry) {
      return PojoMethodFactory.setterPassedOverByBytecode(fieldEntry);
    }
  };

  private final String accessor;
  private final String uses;
  private final String prefix;
  private final String parameters;
  private final String mustExistRule;

  AccessorHint(String accessor, String uses, String prefix, String parameters, String mustExistRule) {
    this.accessor = accessor;
    this.uses = uses;
    this.prefix = prefix;
    this.parameters = parameters;
    this.mustExistRule = mustExistRule;
  }

  abstract PojoMethod accessorOf(PojoField fieldEntry);

  abstract boolean isNamedAfterTheField(PojoField fieldEntry);

  abstract PojoMethod passedOverByBytecode(PojoField fieldEntry);

  /**
   * Affirms the values are equal; the hint is worked out only when they differ.
   */
  void affirmEquals(String message, PojoField fieldEntry, Object expected, Object actual) {
    try {
      Affirm.affirmEquals(SeededMessage.of(message), expected, actual);
    } catch (AssertionError failure) {
      Affirm.affirmEquals(SeededMessage.of(message + hint(fieldEntry)), expected, actual);
      throw failure;
    }
  }

  String hint(PojoField fieldEntry) {
    if (fieldEntry.getDeclaringPojoClass().isRecord())
      return "";
    final String name = accessorOf(fieldEntry).getName();
    final boolean checkedByBytecode = ScopedConfiguration.currentlyChecksAccessorsByBytecode();
    final String option = "validate with ValidatorBuilder.withAccessorsCheckedByBytecode(), which passes over a "
        + accessor + " that never " + uses + " its field; a " + accessor + " it passes over leaves the field without"
        + " one, which only " + mustExistRule + " reports";
    if (!isNamedAfterTheField(fieldEntry))
      return checkedByBytecode ? "" : ". If [" + name + parameters + "] is not the " + accessor + " of field ["
          + fieldEntry.getName() + "], " + option;
    final String prefixed = prefix + Character.toUpperCase(name.charAt(0)) + name.substring(1) + parameters;
    if (!checkedByBytecode)
      return ". [" + name + parameters + "] is named after the field, so it was taken as its " + accessor + ": if it"
          + " is not, add " + prefixed + ", or " + option;
    final PojoMethod passedOver = passedOverByBytecode(fieldEntry);
    final String taken = ". [" + name + parameters + "] is named after the field and " + uses + " it, so it was taken"
        + " as its " + accessor;
    if (passedOver != null)
      return taken + "; [" + passedOver.getName() + parameters + "] was passed over: it never " + uses + " the field";
    return taken + ": if it is not, add " + prefixed;
  }
}
