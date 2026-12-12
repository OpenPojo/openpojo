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

package com.openpojo.reflection.java.runtime;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.exception.ReflectionException;

/**
 * Records (Java 16+) and sealed types (Java 17+), reached reflectively so OpenPojo still compiles and loads on Java 8.
 * On a JDK without the feature every check answers false and every list is empty.
 *
 * @author oshoukry
 */
public final class JavaTypes {
  private static final Method IS_RECORD = classMethod("isRecord");
  private static final Method IS_SEALED = classMethod("isSealed");
  private static final Method GET_RECORD_COMPONENTS = classMethod("getRecordComponents");

  private JavaTypes() {
    throw new UnsupportedOperationException(JavaTypes.class.getName() + " should not be constructed!");
  }

  /**
   * @param type a class, may be null.
   * @return true if the type is a record.
   */
  public static boolean isRecord(Class<?> type) {
    return invokeFlag(IS_RECORD, type);
  }

  /**
   * @param type a class, may be null.
   * @return true if the type is a sealed class or interface.
   */
  public static boolean isSealed(Class<?> type) {
    return invokeFlag(IS_SEALED, type);
  }

  /**
   * @param record a record class.
   * @return the names of its components, in declaration order; empty if the type is not a record.
   */
  public static List<String> getRecordComponentNames(Class<?> record) {
    List<String> names = new ArrayList<String>();
    for (Object component : getRecordComponents(record))
      names.add((String) invoke(component, "getName"));
    return names;
  }

  /**
   * @param record a record class.
   * @return its canonical constructor, whose parameters are the components in declaration order.
   */
  public static Constructor<?> getCanonicalConstructor(Class<?> record) {
    List<Object> components = getRecordComponents(record);
    Class<?>[] types = new Class<?>[components.size()];
    for (int index = 0; index < types.length; index++)
      types[index] = (Class<?>) invoke(components.get(index), "getType");
    try {
      return record.getDeclaredConstructor(types);
    } catch (NoSuchMethodException e) {
      throw ReflectionException.getInstance("Record [" + record + "] has no canonical constructor", e);
    }
  }

  private static List<Object> getRecordComponents(Class<?> record) {
    if (!isRecord(record))
      return Collections.emptyList();
    Object[] components = (Object[]) invoke(GET_RECORD_COMPONENTS, record);
    List<Object> list = new ArrayList<Object>();
    Collections.addAll(list, components);
    return list;
  }

  private static boolean invokeFlag(Method flag, Class<?> type) {
    return flag != null && type != null && (Boolean) invoke(flag, type);
  }

  private static Object invoke(Object target, String methodName) {
    try {
      return invoke(target.getClass().getMethod(methodName), target);
    } catch (NoSuchMethodException e) {
      throw ReflectionException.getInstance(e.getMessage(), e);
    }
  }

  private static Object invoke(Method method, Object target) {
    try {
      return method.invoke(target);
    } catch (Exception e) {
      throw ReflectionException.getInstance("Failed to call [" + method + "] on [" + target + "]", e);
    }
  }

  private static Method classMethod(String name) {
    try {
      return Class.class.getMethod(name);
    } catch (NoSuchMethodException notOnThisJdk) {
      return null;
    }
  }
}
