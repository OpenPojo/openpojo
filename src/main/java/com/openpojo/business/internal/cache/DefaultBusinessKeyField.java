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

package com.openpojo.business.internal.cache;

import java.lang.reflect.Field;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.reflection.exception.ReflectionException;

/**
 * @author oshoukry
 */
public class DefaultBusinessKeyField implements BusinessKeyField {

  private final boolean isComposite;
  private final boolean isCaseSensitive;
  private final boolean isRequired;
  private final Field field;

  /**
   * @param field
   *     A field annotated with {@link BusinessKey}. It is made accessible here; what the JDK says when it refuses
   *     comes out as it is.
   */
  public DefaultBusinessKeyField(Field field) {
    this.field = field;
    BusinessKey annotation = field.getAnnotation(BusinessKey.class);
    isComposite = annotation.composite();
    isCaseSensitive = annotation.caseSensitive();
    isRequired = annotation.required();
    field.setAccessible(true);
  }

  public boolean isComposite() {
    return isComposite;
  }

  public boolean isCaseSensitive() {
    return isCaseSensitive;
  }

  public boolean isRequired() {
    return isRequired;
  }

  public Object get(Object instance) {
    try {
      return field.get(instance);
    } catch (IllegalAccessException | IllegalArgumentException | NullPointerException refused) {
      throw ReflectionException.getInstance(refused.getMessage(), refused);
    }
  }

  public boolean isArray() {
    return field.getType().isArray();
  }

  public String toString() {
    return String.format("DefaultBusinessKeyField [isRequired=%s, isComposite=%s, isCaseSensitive=%s, field=%s]",
        isRequired, isComposite, isCaseSensitive, field);
  }
}
