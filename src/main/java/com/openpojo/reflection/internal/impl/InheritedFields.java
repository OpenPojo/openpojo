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

package com.openpojo.reflection.internal.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoFieldFilter;

/**
 * The walk behind {@link PojoClass#getInheritedPojoFields(PojoFieldFilter...)},
 * {@link PojoClass#getAllPojoFields(PojoFieldFilter...)} and their overloads that take upTo: from a type to each of its
 * direct interfaces, in the order it declares them, then to its superclass, listing each type's fields once, at the
 * first place it is reached. upTo stops only the superclasses.
 */
public final class InheritedFields {

  /**
   * @return the fields pojoClass inherits from all its supertypes, filtered; it can not be modified.
   */
  public static List<PojoField> inherited(final PojoClass pojoClass, final PojoFieldFilter[] filters) {
    return filtered(supertypeFieldsOf(pojoClass, null), filters);
  }

  /**
   * @return the fields pojoClass inherits from its superclasses up to upTo and from all their interfaces, filtered; it
   * can not be modified.
   * @throws IllegalArgumentException
   *     when upTo is null, or neither pojoClass's class nor one of its supertypes.
   */
  public static List<PojoField> inheritedUpTo(final PojoClass pojoClass, final Class<?> upTo,
                                              final PojoFieldFilter[] filters) {
    checkUpTo(pojoClass, upTo);
    return filtered(supertypeFieldsOf(pojoClass, upTo), filters);
  }

  /**
   * @return pojoClass's own fields followed by those it inherits from all its supertypes, filtered; it can not be
   * modified.
   */
  public static List<PojoField> all(final PojoClass pojoClass, final PojoFieldFilter[] filters) {
    return filtered(ownThenInherited(pojoClass, null), filters);
  }

  /**
   * @return pojoClass's own fields followed by {@link #inheritedUpTo(PojoClass, Class, PojoFieldFilter[])}, filtered;
   * it can not be modified.
   * @throws IllegalArgumentException
   *     when upTo is null, or neither pojoClass's class nor one of its supertypes.
   */
  public static List<PojoField> allUpTo(final PojoClass pojoClass, final Class<?> upTo,
                                        final PojoFieldFilter[] filters) {
    checkUpTo(pojoClass, upTo);
    return filtered(ownThenInherited(pojoClass, upTo), filters);
  }

  private static void checkUpTo(final PojoClass pojoClass, final Class<?> upTo) {
    if (upTo == null)
      throw new IllegalArgumentException("upTo can not be null");
    if (!upTo.isAssignableFrom(pojoClass.getClazz()))
      throw new IllegalArgumentException("upTo=[" + upTo.getName() + "] is neither [" + pojoClass.getName()
          + "] nor one of its supertypes");
  }

  private static List<PojoField> ownThenInherited(final PojoClass pojoClass, final Class<?> upTo) {
    final List<PojoField> fields = new ArrayList<PojoField>(pojoClass.getPojoFields());
    fields.addAll(supertypeFieldsOf(pojoClass, upTo));
    return fields;
  }

  /**
   * @param upTo
   *     the type that stops the superclasses, or null to walk every supertype.
   * @return the fields of pojoClass's supertypes, without pojoClass's own.
   */
  private static List<PojoField> supertypeFieldsOf(final PojoClass pojoClass, final Class<?> upTo) {
    final List<PojoField> fields = new ArrayList<PojoField>();
    collectSupertypesOf(pojoClass, upTo, new HashSet<Class<?>>(), fields);
    return fields;
  }

  private static void collectSupertypesOf(final PojoClass type, final Class<?> upTo, final Set<Class<?>> visited,
                                          final List<PojoField> fields) {
    for (final PojoClass interfaze : type.getInterfaces())
      collect(interfaze, upTo, visited, fields);
    collect(type.getSuperClass(), upTo, visited, fields);
  }

  /**
   * Adds type's own fields, unless it was already visited or is a class past upTo, then those of its supertypes.
   */
  private static void collect(final PojoClass type, final Class<?> upTo, final Set<Class<?>> visited,
                              final List<PojoField> fields) {
    if (type == null || isPastUpTo(type, upTo) || !visited.add(type.getClazz()))
      return;
    fields.addAll(type.getPojoFields());
    collectSupertypesOf(type, upTo, visited, fields);
  }

  /**
   * @return true when type is a class past upTo: neither upTo nor a subtype of it. An interface is never past upTo,
   * since only the classes walked lead to one; and with no upTo, nothing is.
   */
  private static boolean isPastUpTo(final PojoClass type, final Class<?> upTo) {
    return upTo != null && !type.isInterface() && !upTo.isAssignableFrom(type.getClazz());
  }

  private static List<PojoField> filtered(final List<PojoField> fields, final PojoFieldFilter[] filters) {
    final List<PojoField> kept = new ArrayList<PojoField>(fields.size());
    for (final PojoField field : fields)
      if (includedByAll(field, filters))
        kept.add(field);
    return Collections.unmodifiableList(kept);
  }

  private static boolean includedByAll(final PojoField field, final PojoFieldFilter[] filters) {
    if (filters != null)
      for (final PojoFieldFilter filter : filters)
        if (filter != null && !filter.include(field))
          return false;
    return true;
  }

  private InheritedFields() {
    throw new UnsupportedOperationException(InheritedFields.class.getName() + " should not be constructed!");
  }
}
