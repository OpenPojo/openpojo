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

package com.openpojo.business.internal.utils;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.internal.cache.BusinessKeyField;
import com.openpojo.business.internal.cache.DefaultBusinessKeyField;

/**
 * This Utility helper class that holds the logic of extracting the {@link BusinessKey} fields from a Class.
 *
 * @author oshoukry
 */
public class BusinessPojoHelper {
  /**
   * Each class keeps its own list, so a class of the same name from another class loader has another, and the list goes
   * when its class does. A class from a parent of OpenPojo's class loader, such as a JDK class, can outlive OpenPojo,
   * but its list is empty and of a JDK type, so it refers to nothing of OpenPojo's.
   */
  private static final ClassValue<List<BusinessKeyField>> BUSINESS_KEY_FIELDS =
      new ClassValue<List<BusinessKeyField>>() {
        @Override
        protected List<BusinessKeyField> computeValue(Class<?> clazz) {
          return findBusinessKeyFields(clazz);
        }
      };

  /**
   * The same fields in an array, which {@link OnePassIdentity} goes over without an iterator. The array is an
   * {@code Object[]}, a JDK type, for the reason above.
   */
  private static final ClassValue<Object[]> BUSINESS_KEY_FIELD_ARRAYS =
      new ClassValue<Object[]>() {
        @Override
        protected Object[] computeValue(Class<?> clazz) {
          return BUSINESS_KEY_FIELDS.get(clazz).toArray();
        }
      };

  /**
   * Get all business keys declared on a class and the parent super classes.
   *
   * @param clazz
   *     The class to introspect.
   * @return The list of fields that are annotated with @BusinessKey, will return an empty list if none are found.
   */
  public static List<BusinessKeyField> getBusinessKeyFields(final Class<?> clazz) {
    return BUSINESS_KEY_FIELDS.get(clazz);
  }

  /**
   * The fields {@link #getBusinessKeyFields(Class)} returns, in the same order, each a {@link BusinessKeyField}.
   *
   * @param clazz
   *     The class to introspect.
   * @return An array every caller shares, so it must not be changed.
   */
  static Object[] getBusinessKeyFieldArray(final Class<?> clazz) {
    return BUSINESS_KEY_FIELD_ARRAYS.get(clazz);
  }

  /**
   * Reads the fields of the class and of each of its parents, and nothing else of them: a method or a constructor
   * that names a type missing at run time is not looked at. A field of such a type makes the JVM refuse the fields of
   * its class, and that comes out as it is, since the keys among them cannot be known.
   */
  private static List<BusinessKeyField> findBusinessKeyFields(final Class<?> clazz) {
    List<BusinessKeyField> businessKeyFields = new LinkedList<BusinessKeyField>();

    for (Class<?> current = clazz; current != null; current = current.getSuperclass()) {
      for (Field field : current.getDeclaredFields()) {
        if (field.isAnnotationPresent(BusinessKey.class))
          businessKeyFields.add(new DefaultBusinessKeyField(field));
      }
    }

    return Collections.unmodifiableList(businessKeyFields);
  }

  private BusinessPojoHelper() {
    throw new UnsupportedOperationException(BusinessPojoHelper.class.getName() +  " should not be constructed!");
  }
}
