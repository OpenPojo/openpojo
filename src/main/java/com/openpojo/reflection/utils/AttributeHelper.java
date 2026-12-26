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

package com.openpojo.reflection.utils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import com.openpojo.reflection.internal.cache.PojoCache;
import com.openpojo.registry.internal.ScopedConfiguration;

/**
 * This Class is responsible for normalizing field names to attribute names. The reason for this is some companies have
 * policies that require all member variables start with "m" or "its" or any of the hungarian notation prefixes.
 *
 * @author oshoukry
 * @deprecated The names OpenPojo tries for a field's accessors are its own business from 2.0. Give a validator its
 *     field prefixes with {@code ValidatorBuilder.withFieldPrefix(..)}. Removed in 2.0.
 */
@Deprecated
public class AttributeHelper {

  private static Set<String> fieldPrefixes = new CopyOnWriteArraySet<String>();

  /**
   * If your fields are prefixed with some pre-defined string register them here. You can register more than one
   * prefix. Registering or unregistering one clears the cached PojoClasses, so they are built again with the change.
   *
   * @param prefix
   *     The prefix to register.
   * @deprecated A registered prefix applies to every later test in the JVM. Give the prefix to the validator that needs
   *     it with {@link com.openpojo.validation.ValidatorBuilder#withFieldPrefix(String)} instead. Removed in 2.0.
   */
  @Deprecated
  public static void registerFieldPrefix(final String prefix) {
    // don't allow null, empty or duplicate prefixes.
    if (prefix != null && prefix.length() > 0 && fieldPrefixes.add(prefix)) {
      PojoCache.clear();
    }
  }

  /**
   * If a prefix is no longer needed unregister it here.
   *
   * @param prefix
   *     The prefix to un-register.
   * @deprecated A registered prefix applies to every later test in the JVM. Give the prefix to the validator that needs
   *     it with {@link com.openpojo.validation.ValidatorBuilder#withFieldPrefix(String)} instead. Removed in 2.0.
   */
  @Deprecated
  public static void unregisterFieldPrefix(final String prefix) {
    if (fieldPrefixes.remove(prefix))
      PojoCache.clear();
  }

  /**
   * This method removes all registered values.
   *
   * @deprecated A registered prefix applies to every later test in the JVM. Give the prefix to the validator that needs
   *     it with {@link com.openpojo.validation.ValidatorBuilder#withFieldPrefix(String)} instead. Removed in 2.0.
   */
  @Deprecated
  public static void clearRegistry() {
    if (!fieldPrefixes.isEmpty()) {
      fieldPrefixes.clear();
      PojoCache.clear();
    }
  }

  /**
   * The names an accessor of this field may be named after: the field's name, its first letter made upper case unless
   * the second letter already is, then the same with a field prefix stripped, if one matches and leaves another name.
   * The prefixes tried are those of the validator that is running, then those registered with
   * {@link #registerFieldPrefix(String)}. The first prefix the field's name equals or starts with decides: one it
   * equals leaves the name as it is, any other is stripped. So with the prefix {@code m}, {@code mName} gives
   * {@code [mName, Name]} and {@code name} gives {@code [Name]}.
   *
   * @param field
   *     the field.
   * @return its name variations: one, or two when a prefix is stripped, the second without it.
   */
  public static List<String> getFieldNameVariations(final Field field) {
    List<String> fieldNameVariations = new ArrayList<String>();
    fieldNameVariations.add(formattedFieldName(field.getName()));
    String withoutPrefix = formattedFieldName(stripPrefix(field.getName()));
    if (!fieldNameVariations.contains(withoutPrefix))
      fieldNameVariations.add(withoutPrefix);
    return fieldNameVariations;
  }

  private static String stripPrefix(final String fieldName) {
    List<String> prefixes = new ArrayList<String>();
    ScopedConfiguration scope = ScopedConfiguration.current();
    if (scope != null)
      prefixes.addAll(scope.getFieldPrefixes());
    prefixes.addAll(fieldPrefixes);
    for (String prefix : prefixes) {
      if (fieldName.equals(prefix))
        return fieldName;
      if (fieldName.startsWith(prefix)) {
        return fieldName.substring(prefix.length(), fieldName.length());
      }
    }
    return fieldName;
  }

  /**
   * Properly formatted field name, this will change the first letter to upper case only if the second letter isn't
   * upper.
   *
   * @param fieldName
   *     The field to proper case.
   * @return Formatted field name.
   */
  private static String formattedFieldName(final String fieldName) {
    if (isSecondLetterUpperCase(fieldName)) {
      return fieldName;
    }
    return camelCase(fieldName);
  }

  private static boolean isSecondLetterUpperCase(String fieldName) {
    return fieldName.length() > 1 && Character.isUpperCase(Character.codePointAt(fieldName, 1));
  }

  private static String camelCase(String fieldName) {
    return fieldName.substring(0, 1).toUpperCase(Locale.ROOT) + fieldName.substring(1, fieldName.length());
  }

  private AttributeHelper() {
    throw new UnsupportedOperationException(AttributeHelper.class.getName() + " should not be constructed!");
  }
}
