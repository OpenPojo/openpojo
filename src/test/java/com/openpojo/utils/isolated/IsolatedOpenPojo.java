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

package com.openpojo.utils.isolated;

import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;

import com.openpojo.validation.utils.ValidationHelper;

/**
 * Runs OpenPojo in a class loader of its own, which sees OpenPojo, the test classes, the JDK and the jars it is given:
 * the way a project's test classpath holds no ASM, or another ASM than the one OpenPojo is built with.
 */
public final class IsolatedOpenPojo {

  private IsolatedOpenPojo() {
  }

  /**
   * What to do with the isolated class loader, which is also the thread's context class loader meanwhile.
   */
  public interface Run<T> {
    T in(ClassLoader isolated) throws Exception;
  }

  /**
   * @param testClass
   *     a class of the test classes.
   * @param jars
   *     the jars the loader sees besides OpenPojo, the test classes and the JDK.
   */
  public static <T> T with(Class<?> testClass, URL[] jars, Run<T> run) throws Exception {
    URL[] classpath = new URL[jars.length + 2];
    classpath[0] = ValidationHelper.class.getProtectionDomain().getCodeSource().getLocation();
    classpath[1] = testClass.getProtectionDomain().getCodeSource().getLocation();
    System.arraycopy(jars, 0, classpath, 2, jars.length);
    ClassLoader jdkOnly = ClassLoader.getSystemClassLoader().getParent();

    URLClassLoader isolated = new URLClassLoader(classpath, jdkOnly);
    Thread thread = Thread.currentThread();
    ClassLoader previous = thread.getContextClassLoader();
    thread.setContextClassLoader(isolated);
    try {
      return run.in(isolated);
    } finally {
      thread.setContextClassLoader(previous);
      isolated.close();
    }
  }

  /**
   * Validates the class with one tester, both loaded by the isolated loader.
   *
   * @return what the validation threw, or null when the class passed.
   */
  public static Throwable validate(ClassLoader isolated, String className, String testerClassName,
                                   String... fieldsToSkip) throws Exception {
    return validate(isolated, false, className, testerClassName, fieldsToSkip);
  }

  /**
   * Validates the class with one tester, both loaded by the isolated loader, by a validator that checks accessors by
   * bytecode.
   *
   * @return what the validation threw, or null when the class passed.
   */
  public static Throwable validateWithAccessorsCheckedByBytecode(ClassLoader isolated, String className,
                                                                 String testerClassName) throws Exception {
    return validate(isolated, true, className, testerClassName);
  }

  private static Throwable validate(ClassLoader isolated, boolean accessorsCheckedByBytecode, String className,
                                    String testerClassName, String... fieldsToSkip) throws Exception {
    Class<?> testerType = isolated.loadClass("com.openpojo.validation.test.Tester");
    Object testers = Array.newInstance(testerType, 1);
    Array.set(testers, 0, newTester(isolated.loadClass(testerClassName), fieldsToSkip));

    Class<?> builderType = isolated.loadClass("com.openpojo.validation.ValidatorBuilder");
    Object builder = builderType.getMethod("create").invoke(null);
    builder = builderType.getMethod("with", testers.getClass()).invoke(builder, testers);
    if (accessorsCheckedByBytecode)
      builder = builderType.getMethod("withAccessorsCheckedByBytecode").invoke(builder);
    Object validator = builderType.getMethod("build").invoke(builder);

    Class<?> pojoClassType = isolated.loadClass("com.openpojo.reflection.PojoClass");
    Object pojoClass = isolated.loadClass("com.openpojo.reflection.impl.PojoClassFactory")
        .getMethod("getPojoClass", Class.class).invoke(null, isolated.loadClass(className));

    Method validate = isolated.loadClass("com.openpojo.validation.Validator").getMethod("validate", pojoClassType);
    try {
      validate.invoke(validator, pojoClass);
    } catch (InvocationTargetException thrown) {
      return thrown.getCause();
    }
    return null;
  }

  private static Object newTester(Class<?> testerType, String[] fieldsToSkip) throws Exception {
    if (fieldsToSkip.length == 0)
      return testerType.getConstructor().newInstance();
    return testerType.getConstructor(String[].class).newInstance((Object) fieldsToSkip);
  }
}
