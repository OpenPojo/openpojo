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
  private static final String NAME_VALUE_TOKEN_FORMAT = "%s=%s";
  private static final String LIST_TOKEN_SEPARATOR = ", ";
  private static final String POJO_CLASS_TO_STRING_FORMAT = "%s [@%s: %s]";
  private static final String ALREADY_PRINTED = "...";

  /**
   * The element of a thread's array that is in use. As many elements follow it as come before it: 128 bytes on each
   * side with 4-byte references.
   */
  private static final int IN_USE = 32;

  /**
   * For each thread an array with one element in use: the objects printed so far by the call in progress on that
   * thread, null between calls. The outermost call empties it with a plain store. A call there can be refused
   * when the stack is nearly full, and the thread would keep the set and print its objects in the short form from
   * then on (#424).
   * <br>
   * The element has 128 bytes of the array on each side, so that it shares its cache line with nothing another
   * thread reads: with a one-element array eight threads printing at once measured 12 to 24% slower.
   */
  private static final ThreadLocal<Object[]> PRINTED = new ThreadLocal<Object[]>() {
    @Override
    protected Object[] initialValue() {
      return new Object[2 * IN_USE + 1];
    }
  };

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
    String valueString = ObjectToString.toString(value);
    return String.format(NAME_VALUE_TOKEN_FORMAT, name, valueString);
  }

  /**
   * This method takes an object instance for a pojoClass and flattens it into a properly formatted string.
   * <br>
   * An object is printed in full once a call: when a field leads to an object this call has already printed, or is
   * printing, that object is shown as its name and hash followed by {@code ...}, which is what ends a loop.
   *
   * @param pojoClass
   *     The meta representation of the instance class.
   * @param instance
   *     The instance to format.
   * @return String formatted, human readable class.
   */
  public static String pojoClassToString(final PojoClass pojoClass, final Object instance) {
    final Object[] array = PRINTED.get();
    @SuppressWarnings("unchecked")
    Set<Object> printed = (Set<Object>) array[IN_USE];
    final boolean outermost = printed == null;
    if (outermost) {
      printed = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
      array[IN_USE] = printed;
    }
    try {
      final String fields = printed.add(instance)
          ? PojoFieldsToString(fieldsToShow(pojoClass), instance)
          : ALREADY_PRINTED;
      return String.format(POJO_CLASS_TO_STRING_FORMAT,
          pojoClass.getName(),
          Integer.toHexString(System.identityHashCode(instance)),
          fields);
    } finally {
      if (outermost)
        array[IN_USE] = null;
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
    String pojoString = "";
    for (int index = 0; index < pojoFields.size(); index++) {
      pojoString += pojoFields.get(index).toString(instance);
      if (index < pojoFields.size() - 1) {
        pojoString += LIST_TOKEN_SEPARATOR;
      }
    }
    return pojoString;
  }

  private ToStringHelper() {
    throw new UnsupportedOperationException(ToStringHelper.class.getName() +  " should not be constructed!");
  }
}
