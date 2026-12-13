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

package com.openpojo.reflection.impl;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.java.runtime.JavaTypes;

import static com.openpojo.reflection.utils.AttributeHelper.getFieldNameVariations;

/**
 * This factory handles various method related operations on given Class or Field.
 *
 * @author oshoukry
 */
public class PojoMethodFactory {

  /**
   * Returns all methods on a given Class. Note: Constructors are treated as methods and will be returned in the list
   * as well.
   *
   * @param clazz
   *     The class to introspect for methods / constructors.
   * @return A list of all methods and constructors in a class.
   */
  public static List<PojoMethod> getPojoMethods(final Class<?> clazz) {
    final List<PojoMethod> pojoMethods = new LinkedList<PojoMethod>();

    for (final Constructor<?> constructor : clazz.getDeclaredConstructors()) {
      pojoMethods.add(new PojoMethodImpl(constructor));
    }

    for (final Method method : clazz.getDeclaredMethods()) {
      pojoMethods.add(new PojoMethodImpl(method));
    }
    return Collections.unmodifiableList(pojoMethods);
  }

  /**
   * Returns a specific method given method name and parameters.
   *
   * @param clazz
   *     The Class that holds the method.
   * @param name
   *     The name of the method to return.
   * @param parameterTypes
   *     The Parameters to match.
   * @return A PojoMethod if found, or null otherwise.
   */
  public static PojoMethod getMethod(final Class<?> clazz, final String name, final Class<?>... parameterTypes) {
    for (final PojoMethod pojoMethod : getPojoMethods(clazz)) {
      if (pojoMethod.getName().equals(name) && Arrays.equals(pojoMethod.getParameterTypes(), parameterTypes)) {
        return pojoMethod;
      }
    }
    return null;
  }

  /**
   * Returns the Getter Method for a field.
   *
   * @param field
   *     The field to lookup the getter on.
   * @return The getter method or null if none exist.
   */
  public static PojoMethod getFieldGetter(final Field field) {
    PojoMethod pojoMethod = null;
    final List<String> bareOnlyNames = bareOnlyNames(field, javaBeansGetMethodNames(field));
    for (final String candidateName : generateGetMethodNames(field)) {
      final Class<?> clazz = field.getDeclaringClass();
      pojoMethod = PojoMethodFactory.getMethod(clazz, candidateName);
      if (pojoMethod != null && bareOnlyNames.contains(candidateName) && !sameStaticness(pojoMethod, field)) {
        logStaticnessMismatch("Getter", pojoMethod, field);
        pojoMethod = null;
        continue;
      }
      if (pojoMethod != null) {
        if (pojoMethod.getReturnType().isAssignableFrom(field.getType())) {
          if (pojoMethod.isAbstract()) {
            logAbstract("Getter", pojoMethod, field, bareOnlyNames.contains(candidateName));
            pojoMethod = null;
          }
          break;
        } else {
          final String message = "Getter=[{0}] in class=[{1}] rejected due non-equal return types [{2} != {3}]";
          final Object[] arguments = { pojoMethod.getName(), field.getDeclaringClass().getName(), pojoMethod.getReturnType(),
              field.getType() };
          // A method named after the field often returns something else, items() streaming a List: no reason to warn.
          if (bareOnlyNames.contains(candidateName))
            LoggerFactory.getLogger(PojoMethodFactory.class).debug(message, arguments);
          else
            LoggerFactory.getLogger(PojoMethodFactory.class).warn(message, arguments);
          pojoMethod = null;
        }
      }
    }
    return pojoMethod;
  }

  /**
   * Returns a list for candidate getter names.
   *
   * @param field
   *     Field to generate the candidate getter names for.
   * @return List of candidate method names.
   */
  private static List<String> generateGetMethodNames(final Field field) {
    final Set<String> names = new LinkedHashSet<String>();
    // A record component's accessor has the component's name: record Point(int x) reads x through x().
    if (!Modifier.isStatic(field.getModifiers()) && JavaTypes.isRecord(field.getDeclaringClass()))
      names.addAll(bareNames(field));
    names.addAll(javaBeansGetMethodNames(field));
    names.addAll(bareNames(field));
    return new ArrayList<String>(names);
  }

  /**
   * get + Name, and for a boolean is + Name and isX() for a field named isX.
   */
  private static List<String> javaBeansGetMethodNames(final Field field) {
    final List<String> names = new LinkedList<String>();
    names.addAll(appendFieldNamesWithPrefix("get", field));
    if (field.getType() == boolean.class || field.getType() == Boolean.class) {
      names.addAll(appendFieldNamesWithPrefix("is", field));
      names.addAll(appendIsNamesWithPrefix("is", field));
    }
    return names;
  }

  /**
   * The bare names that no JavaBeans rule also produces: the checks for methods named after the field apply only to
   * these, so isActive() for a boolean isActive keeps the JavaBeans rule's behaviour.
   */
  private static List<String> bareOnlyNames(final Field field, final List<String> javaBeansNames) {
    final List<String> bareOnlyNames = bareNames(field);
    bareOnlyNames.removeAll(javaBeansNames);
    return bareOnlyNames;
  }

  /**
   * For a field named is + Name, with or without a registered prefix (isX, mIsX), returns prefix + Name (isX, setX).
   */
  private static List<String> appendIsNamesWithPrefix(String prefix, Field field) {
    List<String> appendedList = new ArrayList<String>();
    for (String entry : getFieldNameVariations(field)) {
      if (entry.length() > 2 && entry.startsWith("Is") && Character.isUpperCase(entry.charAt(2)))
        appendedList.add(prefix + entry.substring(2));
    }
    return appendedList;
  }

  /**
   * The field's own name, and its name without a registered prefix: name() and name(..) for name or mName.
   */
  private static List<String> bareNames(Field field) {
    final Set<String> bareNames = new LinkedHashSet<String>();
    bareNames.add(field.getName());
    for (String entry : getFieldNameVariations(field))
      bareNames.add(decapitalize(entry));
    return new ArrayList<String>(bareNames);
  }

  /**
   * Name to name, as the JavaBeans convention reads a property name back; URL stays URL.
   */
  private static String decapitalize(String name) {
    if (name.length() > 1 && Character.isUpperCase(name.charAt(0)) && Character.isUpperCase(name.charAt(1)))
      return name;
    return Character.toLowerCase(name.charAt(0)) + name.substring(1);
  }

  private static List<String> appendFieldNamesWithPrefix(String prefix, Field field) {
    List<String> appendedList = new ArrayList<String>();
    for (String entry : getFieldNameVariations(field)) {
      appendedList.add(prefix + entry);
    }
    return appendedList;
  }

  /**
   * Returns the Setter Method for a field.
   *
   * @param field
   *     The field to lookup the setter on.
   * @return The setter method or null if none exist.
   */
  public static PojoMethod getFieldSetter(final Field field) {
    PojoMethod pojoMethod = null;
    final List<String> bareOnlyNames = bareOnlyNames(field, javaBeansSetMethodNames(field));

    for (final String candidateName : generateSetMethodNames(field)) {
      final Class<?> clazz = field.getDeclaringClass();
      pojoMethod = PojoMethodFactory.getMethod(clazz, candidateName, field.getType());

      if (pojoMethod != null && bareOnlyNames.contains(candidateName) && !sameStaticness(pojoMethod, field)) {
        logStaticnessMismatch("Setter", pojoMethod, field);
        pojoMethod = null;
        continue;
      }
      if (pojoMethod != null && bareOnlyNames.contains(candidateName) && !returnsNothingOrTheInstance(pojoMethod, clazz)) {
        LoggerFactory.getLogger(PojoMethodFactory.class).debug(
            "Setter=[{0}] in class=[{1}] rejected: a method named after the field that returns [{2}] is a query",
            pojoMethod.getName(), clazz.getName(), pojoMethod.getReturnType());
        pojoMethod = null;
        continue;
      }

      if (pojoMethod != null) {
        if (pojoMethod.isAbstract()) {
          logAbstract("Setter", pojoMethod, field, bareOnlyNames.contains(candidateName));
          pojoMethod = null;
        }
        break;
      }
    }
    return pojoMethod;
  }

  /**
   * A method named after the field accesses it only if both are static or both are not: a static factory defaults()
   * is not the getter of an instance field defaults.
   */
  private static boolean sameStaticness(PojoMethod pojoMethod, Field field) {
    return pojoMethod.isStatic() == Modifier.isStatic(field.getModifiers());
  }

  /**
   * An abstract method named after the field is as likely to be anything else as an accessor, so it is rejected at
   * debug; an abstract getX() or setX(..) still warns.
   */
  private static void logAbstract(String accessor, PojoMethod pojoMethod, Field field, boolean bareOnlyName) {
    final String message = "{0}=[{1}] in class=[{2}] rejected due to method being abstract";
    final Object[] arguments = { accessor, pojoMethod.getName(), field.getDeclaringClass().getName() };
    if (bareOnlyName)
      LoggerFactory.getLogger(PojoMethodFactory.class).debug(message, arguments);
    else
      LoggerFactory.getLogger(PojoMethodFactory.class).warn(message, arguments);
  }

  private static void logStaticnessMismatch(String accessor, PojoMethod pojoMethod, Field field) {
    LoggerFactory.getLogger(PojoMethodFactory.class).debug(
        "{0}=[{1}] in class=[{2}] rejected: static-ness differs from field=[{3}]", accessor, pojoMethod.getName(),
        field.getDeclaringClass().getName(), field.getName());
  }

  /**
   * A setter named after the field returns nothing, or the instance itself when it is fluent.
   */
  private static boolean returnsNothingOrTheInstance(PojoMethod pojoMethod, Class<?> clazz) {
    return pojoMethod.getReturnType() == void.class || pojoMethod.getReturnType().isAssignableFrom(clazz);
  }

  /**
   * Returns a list for candidate setter names.
   *
   * @param field
   *     The field to generate for.
   * @return List of candidate setter names, or empty list if there are none.
   */
  private static List<String> generateSetMethodNames(final Field field) {
    final Set<String> names = new LinkedHashSet<String>(javaBeansSetMethodNames(field));
    // On a final field, x(..) named after it can only be a wither returning a copy, never a setter.
    if (!Modifier.isFinal(field.getModifiers()))
      names.addAll(bareNames(field));
    return new ArrayList<String>(names);
  }

  /**
   * set + Name, and setX(..) for a field named isX.
   */
  private static List<String> javaBeansSetMethodNames(final Field field) {
    final List<String> names = new LinkedList<String>();
    names.addAll(appendFieldNamesWithPrefix("set", field));
    names.addAll(appendIsNamesWithPrefix("set", field));
    return names;
  }

  private PojoMethodFactory() {
      throw new UnsupportedOperationException(PojoMethodFactory.class.getName() + " should not be constructed!");
    }
}
