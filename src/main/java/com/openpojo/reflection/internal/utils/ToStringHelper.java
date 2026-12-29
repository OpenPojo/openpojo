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

package com.openpojo.reflection.internal.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.internal.bytecode.asm.SubClassDefinition;

/**
 * This class is a collection of commonly used functions used for various toString(Object) calls.
 *
 * @author oshoukry
 */
public final class ToStringHelper {
  private static final String LIST_TOKEN_SEPARATOR = ", ";
  private static final String ALREADY_PRINTED = "...";

  /**
   * The objects printed so far by the call in progress on this thread; null between calls. The outermost call sets
   * it back to null and does not remove it: removing it measured slower.
   */
  private static final ThreadLocal<Set<Object>> PRINTED = new ThreadLocal<Set<Object>>();

  /**
   * This method formats name value pairs into the proper string format.
   *
   * @param name
   *     The name to format.
   * @param value
   *     The value to format.
   * @return String formatted, human readable name/value pair.
   */
  public static String nameValuePair(final Object name, final Object value) {
    return name + "=" + ObjectToString.toString(value);
  }

  /** Prints the identity of a constant without marking it as visited through an instance field. */
  public static String shortForm(final Object value) {
    return format(value.getClass().getName(), value, ALREADY_PRINTED);
  }

  private static String format(final String name, final Object instance, final String fields) {
    return name + " [@" + Integer.toHexString(System.identityHashCode(instance)) + ": " + fields + "]";
  }

  /**
   * This method takes an object instance for a pojoClass and flattens it into a properly formatted string.
   * <br>
   * Printing an object in full at most once per call breaks cycles. A static field holding an instance of the
   * declaring class uses the short form without adding the value to the set of visited objects.
   *
   * @param pojoClass
   *     The meta representation of the instance class.
   * @param instance
   *     The instance to format.
   * @return String formatted, human readable class.
   */
  public static String pojoClassToString(final PojoClass pojoClass, final Object instance) {
    Set<Object> printed = PRINTED.get();
    final boolean outermost = printed == null;
    if (outermost) {
      printed = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
      PRINTED.set(printed);
    }
    try {
      final String fields = printed.add(instance)
          ? PojoFieldsToString(fieldsToShow(pojoClass), instance)
          : ALREADY_PRINTED;
      return format(pojoClass.getName(), instance, fields);
    } finally {
      if (outermost)
        PRINTED.set(null);
    }
  }

  /**
   * The synthetic fields of a subclass OpenPojo generated, which keep the values of its methods, are not shown.
   */
  private static List<PojoField> fieldsToShow(final PojoClass pojoClass) {
    if (!pojoClass.getName().endsWith(SubClassDefinition.GENERATED_CLASS_POSTFIX))
      return pojoClass.getPojoFields();
    final List<PojoField> fields = new ArrayList<PojoField>();
    for (final PojoField field : pojoClass.getPojoFields())
      if (!field.isSynthetic())
        fields.add(field);
    return fields;
  }

  /**
   * This method takes a list of PojoFields and turns them into token separated name-value pairs.
   *
   * @param pojoFields
   *     The list of pojoFields to render.
   * @param instance
   *     The object instance to get the values out of.
   * @return String formatted, human readable list of pojoFields.
   */
  private static String PojoFieldsToString(final List<PojoField> pojoFields, final Object instance) {
    final StringBuilder text = new StringBuilder();
    for (int index = 0; index < pojoFields.size(); index++) {
      if (index > 0)
        text.append(LIST_TOKEN_SEPARATOR);
      text.append(pojoFields.get(index).toString(instance));
    }
    return text.toString();
  }

  private ToStringHelper() {
    throw new UnsupportedOperationException(ToStringHelper.class.getName() +  " should not be constructed!");
  }
}
