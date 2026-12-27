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
import java.util.List;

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
    com.openpojo.reflection.internal.utils.AttributeHelper.registerFieldPrefix(prefix);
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
    com.openpojo.reflection.internal.utils.AttributeHelper.unregisterFieldPrefix(prefix);
  }

  /**
   * This method removes all registered values.
   *
   * @deprecated A registered prefix applies to every later test in the JVM. Give the prefix to the validator that needs
   *     it with {@link com.openpojo.validation.ValidatorBuilder#withFieldPrefix(String)} instead. Removed in 2.0.
   */
  @Deprecated
  public static void clearRegistry() {
    com.openpojo.reflection.internal.utils.AttributeHelper.clearRegistry();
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
    return com.openpojo.reflection.internal.utils.AttributeHelper.getFieldNameVariations(field);
  }

  private AttributeHelper() {
    throw new UnsupportedOperationException(AttributeHelper.class.getName() + " should not be constructed!");
  }
}
