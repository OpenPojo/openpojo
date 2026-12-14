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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.openpojo.reflection.exception.ReflectionException;

/**
 * Records (Java 16+) and sealed types (Java 17+), reached reflectively so OpenPojo still compiles and loads on Java 8.
 * On a JDK without the feature every check answers false and every list is empty.
 * <br>
 * This class is internal to OpenPojo and may change: ask {@code PojoClass.isRecord()} or {@code isSealed()} instead.
 *
 * @author oshoukry
 */
public final class JavaTypes {
  private static final Method IS_RECORD = classMethod("isRecord");
  private static final Method IS_SEALED = classMethod("isSealed");
  private static final Method GET_RECORD_COMPONENTS = classMethod("getRecordComponents");
  private static final Method RECORD_COMPONENT_GET_NAME = recordComponentMethod("getName");

  private static final ClassLoader PLATFORM_CLASS_LOADER = platformClassLoader();

  private JavaTypes() {
    throw new UnsupportedOperationException(JavaTypes.class.getName() + " should not be constructed!");
  }

  /**
   * @param type a class.
   * @return true for a class of the JDK itself: one the boot class loader or the platform class loader (the extension
   * class loader on JDK 8) loaded. Its fields are its own business; from JDK 16 most cannot be read without --add-opens.
   */
  public static boolean isJdkClass(Class<?> type) {
    final ClassLoader loader = type.getClassLoader();
    return loader == null || loader == PLATFORM_CLASS_LOADER;
  }

  /**
   * @return the loader just below the boot loader in the system class loader's chain, whatever custom loader
   * -Djava.system.class.loader puts in it.
   */
  private static ClassLoader platformClassLoader() {
    ClassLoader loader = ClassLoader.getSystemClassLoader();
    while (loader != null && loader.getParent() != null)
      loader = loader.getParent();
    return loader;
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
