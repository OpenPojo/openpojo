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
import com.openpojo.reflection.java.runtime.JavaRuntime;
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
    final Class<?> clazz = field.getDeclaringClass();
    for (final Candidate candidate : generateGetMethodNames(field)) {
      final PojoMethod pojoMethod = PojoMethodFactory.getMethod(clazz, candidate.name);
      if (pojoMethod == null || candidate.cannotAccess("Getter", pojoMethod, field))
        continue;
      if (!pojoMethod.getReturnType().isAssignableFrom(field.getType())) {
        candidate.logRejection("Getter=[{0}] in class=[{1}] rejected due non-equal return types [{2} != {3}]",
            pojoMethod.getName(), clazz.getName(), pojoMethod.getReturnType(), field.getType());
        continue;
      }
      if (pojoMethod.isAbstract()) {
        candidate.logRejection("Getter=[{0}] in class=[{1}] rejected due to method being abstract",
            pojoMethod.getName(), clazz.getName());
        return null;
      }
      if (candidate.neverReads(pojoMethod, field))
        continue;
      return pojoMethod;
    }
    return null;
  }

  /**
   * Returns a list for candidate getter names.
   *
   * @param field
   *     Field to generate the candidate getter names for.
   * @return List of candidate method names.
   */
  private static List<Candidate> generateGetMethodNames(final Field field) {
    // A record component's accessor has the component's name: record Point(int x) reads x through x().
    final boolean bareNamesFirst = !Modifier.isStatic(field.getModifiers())
        && JavaTypes.isRecord(field.getDeclaringClass());
    return Candidate.of(concat(javaBeansGetMethodNames(field), lombokGetMethodNames(field)), bareNames(field),
        bareNamesFirst);
  }

  /**
   * get + Name, and for a boolean is + Name and isX() for a field named isX.
   */
  private static List<String> javaBeansGetMethodNames(final Field field) {
    final List<String> names = new LinkedList<String>();
    names.addAll(appendFieldNamesWithPrefix("get", field));
    if (isBoolean(field)) {
      names.addAll(appendFieldNamesWithPrefix("is", field));
      names.addAll(appendIsNamesWithPrefix("is", field));
    }
    return names;
  }

  /**
   * Lombok's getter names, getAField() and for a boolean isAFlag(), where JavaBeans names them getaField() and
   * isaFlag().
   */
  private static List<String> lombokGetMethodNames(final Field field) {
    final List<String> names = new LinkedList<String>();
    names.addAll(appendLombokNamesWithPrefix("get", field));
    if (isBoolean(field))
      names.addAll(appendLombokNamesWithPrefix("is", field));
    return names;
  }

  private static boolean isBoolean(final Field field) {
    return field.getType() == boolean.class || field.getType() == Boolean.class;
  }

  private static List<String> concat(List<String> first, List<String> second) {
    final List<String> names = new ArrayList<String>(first);
    names.addAll(second);
    return names;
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

  /**
   * For a name whose second letter is upper case, aField or aField without a registered prefix, JavaBeans keeps it as
   * it is, getaField(), while Lombok capitalizes it, getAField(). Returns prefix + the capitalized name.
   */
  private static List<String> appendLombokNamesWithPrefix(String prefix, Field field) {
    List<String> appendedList = new ArrayList<String>();
    for (String entry : getFieldNameVariations(field)) {
      if (Character.isLowerCase(entry.charAt(0)))
        appendedList.add(prefix + Character.toUpperCase(entry.charAt(0)) + entry.substring(1));
    }
    return appendedList;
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
    final Class<?> clazz = field.getDeclaringClass();
    for (final Candidate candidate : generateSetMethodNames(field)) {
      final PojoMethod pojoMethod = PojoMethodFactory.getMethod(clazz, candidate.name, field.getType());
      if (pojoMethod == null || candidate.cannotAccess("Setter", pojoMethod, field))
        continue;
      if (candidate.bareName && !returnsNothingOrTheInstance(pojoMethod, clazz)) {
        candidate.logRejection(
            "Setter=[{0}] in class=[{1}] rejected: a method named after the field that returns [{2}] is a query",
            pojoMethod.getName(), clazz.getName(), pojoMethod.getReturnType());
        continue;
      }
      if (pojoMethod.isAbstract()) {
        candidate.logRejection("Setter=[{0}] in class=[{1}] rejected due to method being abstract",
            pojoMethod.getName(), clazz.getName());
        return null;
      }
      if (candidate.isAWither(pojoMethod, field))
        continue;
      return pojoMethod;
    }
    return null;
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
  private static List<Candidate> generateSetMethodNames(final Field field) {
    // On a final field, x(..) named after it can only be a wither returning a copy, never a setter.
    final List<String> bareNames = Modifier.isFinal(field.getModifiers())
        ? Collections.<String>emptyList()
        : bareNames(field);
    return Candidate.of(concat(javaBeansSetMethodNames(field), lombokSetMethodNames(field)), bareNames, false);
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

  /**
   * Lombok's setter name, setAField(..), where JavaBeans names it setaField(..).
   */
  private static List<String> lombokSetMethodNames(final Field field) {
    return appendLombokNamesWithPrefix("set", field);
  }

  /**
   * A candidate accessor name, and whether it comes only from the field's bare name. Such a name gets the checks for
   * methods named after the field, and its rejection is logged at debug: name() is as likely to be anything else as
   * an accessor, while a rejected getX(), isX() or setX(..) still warns. A name a JavaBeans rule also produces, isX()
   * for a boolean isX, keeps that rule's behaviour.
   */
  private static final class Candidate {
    private final String name;
    private final boolean bareName;

    private Candidate(String name, boolean bareName) {
      this.name = name;
      this.bareName = bareName;
    }

    private static List<Candidate> of(List<String> prefixedNames, List<String> bareNames, boolean bareNamesFirst) {
      final Set<String> names = new LinkedHashSet<String>();
      if (bareNamesFirst)
        names.addAll(bareNames);
      names.addAll(prefixedNames);
      names.addAll(bareNames);
      final List<Candidate> candidates = new ArrayList<Candidate>(names.size());
      for (String name : names)
        candidates.add(new Candidate(name, !prefixedNames.contains(name)));
      return candidates;
    }

    /**
     * A method named after the field accesses it only if:
     * <ul>
     * <li>both are static or both are not: a static factory defaults() is not the getter of an instance field
     * defaults;</li>
     * <li>it is not private: a private name() is a helper of the class, which no caller outside it can use;</li>
     * <li>no JDK class or interface the class extends declares it: next() of an Iterator and size() of a Collection
     * keep that meaning, whatever the field next or size holds. A record's accessor is the accessor of its component,
     * whatever it implements.</li>
     * </ul>
     */
    private boolean cannotAccess(String accessor, PojoMethod pojoMethod, Field field) {
      if (!bareName)
        return false;
      if (pojoMethod.isStatic() != Modifier.isStatic(field.getModifiers()))
        return rejectBareName(accessor, pojoMethod, field, "static-ness differs from field=[{3}]");
      if (pojoMethod.isPrivate())
        return rejectBareName(accessor, pojoMethod, field, "a private method is not the accessor of field=[{3}]");
      if (!isRecordComponent(field) && declaredByTheJdk(field.getDeclaringClass(), pojoMethod))
        return rejectBareName(accessor, pojoMethod, field, "a JDK type declares it, so it is not the accessor of "
            + "field=[{3}]");
      return false;
    }

    /**
     * A method named after the field that never reads it has another job than its getter: size() that counts a list's
     * items. Its bytecode is read with ASM; without ASM, or when the class file cannot be read, the method is taken.
     */
    private boolean neverReads(PojoMethod pojoMethod, Field field) {
      if (!bareName || isRecordComponent(field) || FieldUses.mayRead(field, pojoMethod))
        return false;
      return rejectBareName("Getter", pojoMethod, field, "it never reads field=[{3}]");
    }

    /**
     * A method named after the field that returns something and never writes the field is a wither, not its setter:
     * name(..) that returns a changed copy. A void name(..) can only be a setter, so a broken one is still found and
     * fails SetterTester. The bytecode is read as for {@link #neverReads(PojoMethod, Field)}.
     */
    private boolean isAWither(PojoMethod pojoMethod, Field field) {
      if (!bareName || isRecordComponent(field) || pojoMethod.getReturnType() == void.class
          || FieldUses.mayWrite(field, pojoMethod))
        return false;
      return rejectBareName("Setter", pojoMethod, field, "it returns [{4}] and never writes field=[{3}]");
    }

    private static boolean isRecordComponent(Field field) {
      return !Modifier.isStatic(field.getModifiers()) && JavaTypes.isRecord(field.getDeclaringClass());
    }

    /**
     * @return true when a JDK class or interface above the class declares a method it can override with this name and
     * these parameters.
     */
    private static boolean declaredByTheJdk(Class<?> clazz, PojoMethod pojoMethod) {
      final Set<Class<?>> supertypes = new LinkedHashSet<Class<?>>();
      addSupertypes(clazz, supertypes);
      for (Class<?> supertype : supertypes)
        if (JavaRuntime.isJdkClass(supertype) && declaresOverridable(supertype, pojoMethod))
          return true;
      return false;
    }

    private static void addSupertypes(Class<?> type, Set<Class<?>> supertypes) {
      if (type.getSuperclass() != null && supertypes.add(type.getSuperclass()))
        addSupertypes(type.getSuperclass(), supertypes);
      for (Class<?> anInterface : type.getInterfaces())
        if (supertypes.add(anInterface))
          addSupertypes(anInterface, supertypes);
    }

    /**
     * Only a public or protected instance method of the JDK can be overridden outside the JDK's packages.
     */
    private static boolean declaresOverridable(Class<?> type, PojoMethod pojoMethod) {
      try {
        final Method method = type.getDeclaredMethod(pojoMethod.getName(), pojoMethod.getParameterTypes());
        final int modifiers = method.getModifiers();
        return !Modifier.isStatic(modifiers) && (Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers));
      } catch (NoSuchMethodException notDeclared) {
        return false;
      }
    }

    private static boolean rejectBareName(String accessor, PojoMethod pojoMethod, Field field, String reason) {
      LoggerFactory.getLogger(PojoMethodFactory.class).debug("{0}=[{1}] in class=[{2}] rejected: " + reason,
          accessor, pojoMethod.getName(), field.getDeclaringClass().getName(), field.getName(),
          pojoMethod.getReturnType().getName());
      return true;
    }

    private void logRejection(String message, Object... arguments) {
      if (bareName)
        LoggerFactory.getLogger(PojoMethodFactory.class).debug(message, arguments);
      else
        LoggerFactory.getLogger(PojoMethodFactory.class).warn(message, arguments);
    }
  }

  private PojoMethodFactory() {
      throw new UnsupportedOperationException(PojoMethodFactory.class.getName() + " should not be constructed!");
    }
}
