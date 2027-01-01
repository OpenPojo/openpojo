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

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Reflective access under strong encapsulation (JDK 16+): try to open a member instead of failing, and say how to
 * open it when the JDK refuses.
 * <p>
 * The java.lang.Module API is reached reflectively so this class still loads on Java 8.
 * <p>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class Accessibility {

  private Accessibility() {
    throw new UnsupportedOperationException(Accessibility.class.getName() + " should not be constructed!");
  }

  /**
   * Calls setAccessible(true) and reports whether it worked.
   *
   * @param accessibleObject the field, method or constructor to open.
   * @return false when the JDK refused, for example with InaccessibleObjectException because the declaring module
   * does not open the package.
   */
  public static boolean trySetAccessible(AccessibleObject accessibleObject) {
    try {
      accessibleObject.setAccessible(true);
      return true;
    } catch (RuntimeException refused) {
      return false;
    }
  }

  /**
   * @param member a field, method or constructor.
   * @return a message saying the member could not be opened and, when the JDK knows its module, the --add-opens flag
   * that would open it.
   */
  public static String inaccessibleMessage(Member member) {
    return inaccessibleMessage(member.toString(), member.getDeclaringClass());
  }

  /**
   * @param what           what could not be reached, as it should read in the message.
   * @param declaringClass the class declaring it.
   * @return a message saying it could not be opened and, when the JDK knows the module, the --add-opens flag that
   * would open it.
   */
  public static String inaccessibleMessage(String what, Class<?> declaringClass) {
    String message = "OpenPojo cannot reach [" + what + "]: the JDK refused to make it accessible.";
    String flag = addOpensFlag(declaringClass);
    if (flag != null)
      message += " To let OpenPojo reach it, start the test JVM with [" + flag + "].";
    return message;
  }

  /**
   * @param member a field that could not be written.
   * @return why a final field cannot be written and what to do about it: the flag it names allows the write to
   * ALL-UNNAMED when OpenPojo is on the class path, to its module com.openpojo when it is on the module path. For a
   * static final field and for a record's field it names no flag: no JDK allows writing them.
   */
  public static String finalFieldWriteMessage(Member member) {
    return finalFieldWriteMessage(member, Accessibility.class);
  }

  static String finalFieldWriteMessage(Member member, Class<?> writer) {
    if (Modifier.isStatic(member.getModifiers()))
      return "Cannot write [" + member + "]: no JDK allows writing a static final field through reflection.";
    if (JavaTypes.isRecord(member.getDeclaringClass()))
      return "Cannot write [" + member + "]: no JDK allows writing a record's field through reflection.";
    return "Cannot write final field [" + member + "]: this JVM denies reflective writes to final fields (JEP 500)."
        + " Set the field through the constructor instead, or start the test JVM with"
        + " [--enable-final-field-mutation=" + moduleOrAllUnnamed(writer) + "].";
  }

  /**
   * @param type a class.
   * @return the flag that opens the type's package to OpenPojo: "--add-opens module/package=ALL-UNNAMED" when OpenPojo
   * is on the class path, "--add-opens module/package=com.openpojo" when it is on the module path; or null on Java 8,
   * for the unnamed module, or when the module cannot be read.
   */
  public static String addOpensFlag(Class<?> type) {
    return addOpensFlag(type, Accessibility.class);
  }

  static String addOpensFlag(Class<?> type, Class<?> openedTo) {
    if (type == null || JavaRuntime.featureVersion() < 9)
      return null;
    String moduleName = moduleName(type);
    if (moduleName == null)
      return null;
    String className = type.getName();
    int lastDot = className.lastIndexOf('.');
    if (lastDot < 0)
      return null;
    return "--add-opens " + moduleName + "/" + className.substring(0, lastDot) + "=" + moduleOrAllUnnamed(openedTo);
  }

  private static String moduleOrAllUnnamed(Class<?> type) {
    String moduleName = moduleName(type);
    return moduleName == null ? "ALL-UNNAMED" : moduleName;
  }

  private static String moduleName(Class<?> type) {
    try {
      Object module = Class.class.getMethod("getModule").invoke(type);
      Method getName = module.getClass().getMethod("getName");
      return (String) getName.invoke(module);
    } catch (Exception unavailable) {
      return null;
    }
  }
}
