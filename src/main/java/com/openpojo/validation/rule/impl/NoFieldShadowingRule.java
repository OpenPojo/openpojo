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

package com.openpojo.validation.rule.impl;

import java.io.Serializable;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.validation.Violations;
import com.openpojo.validation.rule.Rule;

//@formatter:off
/**
 * This rule ensures that no subclass shadows fields defined in a parent class.
 * A static field with the name of a static field of a parent class is left alone, such as a logger that each class
 * declares.
 *
 *{@code
 *  For example:
 *   Public class A {
 *     private String myString;
 *   }
 *
 *   Public class B extends A {
 *     private String myString;
 *   }
 *}
 *
 * @author oshoukry
 *
 */
//@formatter:on
public class NoFieldShadowingRule implements Rule {

  private static final String SERIAL_VERSION_UID_FIELD_NAME = "serialVersionUID";
  private static final Class<?> SERIAL_VERSION_UID_FIELD_TYPE = long.class;
  private List<String> fieldNamesToSkip;

  public NoFieldShadowingRule(String... fieldNamesToSkip) {
    this.fieldNamesToSkip = Arrays.asList(fieldNamesToSkip);
  }

  public void evaluate(final PojoClass pojoClass) {
    Violations.evaluate(this, pojoClass);
  }

  public void evaluate(final PojoClass pojoClass, final Violations violations) {
    final List<PojoField> parentPojoFields = new LinkedList<PojoField>();
    PojoClass parentPojoClass = pojoClass.getSuperClass();
    while (parentPojoClass != null) {
      parentPojoFields.addAll(parentPojoClass.getPojoFields());
      parentPojoClass = parentPojoClass.getSuperClass();
    }

    final List<PojoField> childPojoFields = pojoClass.getPojoFields();
    for (final PojoField childPojoField : childPojoFields) {
      if (!childPojoField.isSynthetic() && !isSerializable(childPojoField, pojoClass) && !inSkipList(childPojoField)
          && shadows(childPojoField, parentPojoFields))
        violations.add(String.format("Field=[%s] shadows field with the same name in parent class=[%s]",
            childPojoField, parentPojoFields));
    }

  }

  private boolean inSkipList(PojoField field) {
    for (String skipEntry : fieldNamesToSkip)
      if (skipEntry.equals(field.getName()))
        return true;

    return false;
  }

  /**
   * A private field of a class that ships with the JDK, such as Enum.name or Throwable.cause, cannot be renamed,
   * so a field of the same name in a subclass is not reported.
   */
  private boolean isHiddenJdkField(final PojoField parentPojoField) {
    Class<?> declaringClass = parentPojoField.getDeclaringPojoClass().getClazz();
    return parentPojoField.isPrivate() && declaringClass.getClassLoader() == null;
  }

  private boolean isSerializable(PojoField field, PojoClass pojoClass) {
    return field.getName().equals(SERIAL_VERSION_UID_FIELD_NAME)
        && Serializable.class.isAssignableFrom(pojoClass.getClazz())
        && field.getType().equals(SERIAL_VERSION_UID_FIELD_TYPE);
  }

  private boolean shadows(final PojoField field, final List<PojoField> parentPojoFields) {
    for (final PojoField parentPojoField : parentPojoFields) {
      if (parentPojoField.getName().equals(field.getName()) && !(field.isStatic() && parentPojoField.isStatic())
          && !isHiddenJdkField(parentPojoField)) {
        return true;
      }
    }
    return false;
  }

}
