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

package com.openpojo.reflection.internal.runtime;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.openpojo.reflection.exception.ReflectionException;

/**
 * Records (Java 16+) and sealed types (Java 17+), reached reflectively so OpenPojo still compiles and loads on Java 8.
 * On a JDK without the feature every check answers false and every list is empty. The class of an enum constant that
 * has a body is recognised on every JDK.
 * <br>
 * This class is internal to OpenPojo and may change: ask {@code PojoClass.isRecord()} or {@code isSealed()} instead.
 *
 * @author oshoukry
 */
public final class JavaTypes {
  private static final Method IS_RECORD = classMethod("isRecord");
  private static final Method IS_SEALED = classMethod("isSealed");
  private static final Method GET_PERMITTED_SUBCLASSES = classMethod("getPermittedSubclasses");
  private static final Method GET_RECORD_COMPONENTS = classMethod("getRecordComponents");
  private static final Method RECORD_COMPONENT_GET_NAME = recordComponentMethod("getName");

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
   * @param type a class, may be null.
   * @return true if the type is the class the compiler makes for an enum constant that has a body, such as
   *     {@code Operation$1} for {@code ADD { ... }}: its superclass is the enum, and {@code Class.isEnum()} is false
   *     for it.
   */
  public static boolean isEnumConstantBody(Class<?> type) {
    final Class<?> superclass = type == null ? null : type.getSuperclass();
    return superclass != null && superclass.isEnum();
  }

  /**
   * @param type a class, may be null.
   * @return the subclasses or subinterfaces a sealed type permits that the JDK could load; empty if it is not sealed.
   */
  public static List<Class<?>> getPermittedSubclasses(Class<?> type) {
    List<Class<?>> permitted = new ArrayList<Class<?>>();
    if (isSealed(type))
      permitted.addAll(Arrays.asList((Class<?>[]) invoke(GET_PERMITTED_SUBCLASSES, type)));
    return permitted;
  }

  /**
   * @param record a record class.
   * @return the names of its components, in declaration order; empty if the type is not a record.
   */
  public static List<String> getRecordComponentNames(Class<?> record) {
    List<String> names = new ArrayList<String>();
    if (!isRecord(record))
      return names;
    for (Object component : (Object[]) invoke(GET_RECORD_COMPONENTS, record))
      names.add((String) invoke(RECORD_COMPONENT_GET_NAME, component));
    return names;
  }

  private static boolean invokeFlag(Method flag, Class<?> type) {
    return flag != null && type != null && (Boolean) invoke(flag, type);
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

  private static Method recordComponentMethod(String name) {
    try {
      return Class.forName("java.lang.reflect.RecordComponent").getMethod(name);
    } catch (ClassNotFoundException notOnThisJdk) {
      return null;
    } catch (NoSuchMethodException notOnThisJdk) {
      return null;
    }
  }
}
