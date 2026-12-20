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

package com.openpojo.reflection.internal.impl;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.impl.PojoMethodFactory;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.reflection.internal.runtime.JavaTypes;
import com.openpojo.registry.internal.ScopedConfiguration;

import static com.openpojo.reflection.utils.AttributeHelper.getFieldNameVariations;

/**
 * Finds a field's getter and setter among the methods named after it: the getter or setter prefixes of the validator
 * running on this thread first, then JavaBeans and Lombok names, then the bare name, under the rules each candidate
 * must meet. PojoMethodFactory's getFieldGetter and getFieldSetter use it, and it logs the candidates it rejects under
 * PojoMethodFactory's logger, as they did.
 * <br>
 * This class is internal to OpenPojo and may change: AccessorHint words the hints of GetterTester and SetterTester
 * with its other public methods.
 */
public final class AccessorSearch {

  private AccessorSearch() {
    throw new UnsupportedOperationException(AccessorSearch.class.getName() + " should not be constructed!");
  }

  /**
   * @param field
   *     the field to find the getter of.
   * @return the field's getter, or null when it has none.
   */
  public static PojoMethod getter(final Field field) {
    return selectGetter(field, new Selection(true)).chosen;
  }

  /**
   * @param field
   *     the field to find the setter of.
   * @return the field's setter, or null when it has none.
   */
  public static PojoMethod setter(final Field field) {
    return selectSetter(field, new Selection(true)).chosen;
  }

  private static Selection selectGetter(final Field field, final Selection selection) {
    final Class<?> clazz = field.getDeclaringClass();
    for (final Candidate candidate : generateGetMethodNames(field)) {
      final PojoMethod pojoMethod = PojoMethodFactory.getMethod(clazz, candidate.name);
      if (pojoMethod == null || candidate.cannotAccess(selection, "Getter", pojoMethod, field))
        continue;
      if (!pojoMethod.getReturnType().isAssignableFrom(field.getType())) {
        candidate.logRejection(selection, "Getter=[{0}] in class=[{1}] rejected due non-equal return types"
            + " [{2} != {3}]", pojoMethod.getName(), clazz.getName(), pojoMethod.getReturnType(), field.getType());
        continue;
      }
      if (pojoMethod.isAbstract()) {
        candidate.logRejection(selection, "Getter=[{0}] in class=[{1}] rejected due to method being abstract",
            pojoMethod.getName(), clazz.getName());
        if (candidate.kind == Kind.ADDED_PREFIX)
          continue;
        return selection;
      }
      if (candidate.neverReads(selection, pojoMethod, field))
        continue;
      return selection.chose(pojoMethod);
    }
    return selection;
  }

  /**
   * @param pojoField
   *     a field.
   * @return true when the field's getter is named after the field itself, as name() for a field name or mName, rather
   * than get or is + its name, or a getter prefix of the validator running on this thread + its name. A record
   * component's accessor does not count: it is the component's getter by definition.
   */
  public static boolean isGetterNamedAfterTheField(final PojoField pojoField) {
    final Field field = declaredField(pojoField);
    return pojoField.hasGetter() && field != null && !isRecordComponent(field)
        && isNamedAfterTheField(field, pojoField.getGetter(), prefixedGetMethodNames(field));
  }

  /**
   * @param pojoField
   *     a field.
   * @return true when the field's setter is named after the field itself, as name(..) for a field name or mName,
   * rather than set + its name, or a setter prefix of the validator running on this thread + its name.
   */
  public static boolean isSetterNamedAfterTheField(final PojoField pojoField) {
    final Field field = declaredField(pojoField);
    return pojoField.hasSetter() && field != null
        && isNamedAfterTheField(field, pojoField.getSetter(), prefixedSetMethodNames(field));
  }

  /**
   * @param pojoField
   *     a field.
   * @return the first getX() or isX(), or getter named with a getter prefix, of the field that the validator running
   * on this thread, built with ValidatorBuilder.withAccessorsCheckedByBytecode(), passed over because it never reads
   * the field; null when there is none, or no such validator runs.
   */
  public static PojoMethod getterPassedOverByBytecode(final PojoField pojoField) {
    final Field field = declaredField(pojoField);
    return field == null ? null : selectGetter(field, new Selection(false)).passedOver;
  }

  /**
   * @param pojoField
   *     a field.
   * @return the first setX(..), or setter named with a setter prefix, of the field that the validator running on this
   * thread, built with ValidatorBuilder.withAccessorsCheckedByBytecode(), passed over because it never writes the
   * field; null when there is none, or no such validator runs.
   */
  public static PojoMethod setterPassedOverByBytecode(final PojoField pojoField) {
    final Field field = declaredField(pojoField);
    return field == null ? null : selectSetter(field, new Selection(false)).passedOver;
  }

  private static boolean isNamedAfterTheField(Field field, PojoMethod accessor, List<String> prefixedNames) {
    return bareNames(field).contains(accessor.getName()) && !prefixedNames.contains(accessor.getName());
  }

  private static Field declaredField(PojoField pojoField) {
    try {
      return pojoField.getDeclaringPojoClass().getClazz().getDeclaredField(pojoField.getName());
    } catch (NoSuchFieldException notDeclaredThere) {
      return null;
    }
  }

  /**
   * Returns a list for candidate getter names.
   *
   * @param field
   *     Field to generate the candidate getter names for.
   * @return List of candidate method names.
   */
  private static List<Candidate> generateGetMethodNames(final Field field) {
    return Candidate.of(addedGetMethodNames(field), standardGetMethodNames(field), bareNames(field),
        isRecordComponent(field));
  }

  /**
   * The names a getter may have other than the field's bare name: the added names, then the standard ones.
   */
  private static List<String> prefixedGetMethodNames(final Field field) {
    final List<String> names = addedGetMethodNames(field);
    names.addAll(standardGetMethodNames(field));
    return names;
  }

  /**
   * Each getter prefix of the validator running on this thread, in the order it was added, in its JavaBeans form, then
   * its Lombok form.
   */
  private static List<String> addedGetMethodNames(final Field field) {
    final List<String> names = new ArrayList<String>();
    for (String prefix : ScopedConfiguration.currentGetterPrefixes()) {
      names.addAll(appendFieldNamesWithPrefix(prefix, field));
      names.addAll(appendLombokNamesWithPrefix(prefix, field));
    }
    return names;
  }

  /**
   * get and is, in their JavaBeans forms, then their Lombok forms.
   */
  private static List<String> standardGetMethodNames(final Field field) {
    final List<String> names = javaBeansGetMethodNames(field);
    names.addAll(lombokGetMethodNames(field));
    return names;
  }

  /**
   * A record component's accessor has the component's name: record Point(int x) reads x through x(). Its bare name is
   * tried first, and it is the accessor whatever it implements or reads.
   */
  private static boolean isRecordComponent(Field field) {
    return !Modifier.isStatic(field.getModifiers()) && JavaTypes.isRecord(field.getDeclaringClass());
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


  private static Selection selectSetter(final Field field, final Selection selection) {
    final Class<?> clazz = field.getDeclaringClass();
    for (final Candidate candidate : generateSetMethodNames(field)) {
      final PojoMethod pojoMethod = PojoMethodFactory.getMethod(clazz, candidate.name, field.getType());
      if (pojoMethod == null || candidate.cannotAccess(selection, "Setter", pojoMethod, field)
          || candidate.isAStaticFactory(selection, pojoMethod, field))
        continue;
      if (candidate.kind == Kind.BARE_NAME && !returnsNothingOrTheInstance(pojoMethod, clazz)) {
        candidate.logRejection(selection,
            "Setter=[{0}] in class=[{1}] rejected: a method named after the field that returns [{2}] is a query",
            pojoMethod.getName(), clazz.getName(), pojoMethod.getReturnType());
        continue;
      }
      if (pojoMethod.isAbstract()) {
        candidate.logRejection(selection, "Setter=[{0}] in class=[{1}] rejected due to method being abstract",
            pojoMethod.getName(), clazz.getName());
        if (candidate.kind == Kind.ADDED_PREFIX)
          continue;
        return selection;
      }
      if (candidate.neverWrites(selection, pojoMethod, field))
        continue;
      return selection.chose(pojoMethod);
    }
    return selection;
  }

  /**
   * What one search for a field's accessor found: the accessor it chose, and the first getX(), isX() or setX(..), or
   * name made with a validator's prefix, it passed over for never reading or writing the field. Only the search that
   * builds a PojoField logs its rejections.
   */
  private static final class Selection {
    private final boolean logs;
    private PojoMethod chosen;
    private PojoMethod passedOver;

    private Selection(boolean logs) {
      this.logs = logs;
    }

    private Selection chose(PojoMethod pojoMethod) {
      chosen = pojoMethod;
      return this;
    }

    private void passedOver(PojoMethod pojoMethod) {
      if (passedOver == null)
        passedOver = pojoMethod;
    }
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
    return Candidate.of(addedSetMethodNames(field), standardSetMethodNames(field), bareNames, false);
  }

  /**
   * The names a setter may have other than the field's bare name: the added names, then the standard ones.
   */
  private static List<String> prefixedSetMethodNames(final Field field) {
    final List<String> names = addedSetMethodNames(field);
    names.addAll(standardSetMethodNames(field));
    return names;
  }

  /**
   * Each setter prefix of the validator running on this thread, in the order it was added, in the forms set takes.
   */
  private static List<String> addedSetMethodNames(final Field field) {
    final List<String> names = new ArrayList<String>();
    for (String prefix : ScopedConfiguration.currentSetterPrefixes())
      names.addAll(setMethodNames(prefix, field));
    return names;
  }

  private static List<String> standardSetMethodNames(final Field field) {
    return setMethodNames("set", field);
  }

  /**
   * The JavaBeans forms, prefix + Name and prefix + X for a field named isX (setX(..), withX(..)), then the Lombok
   * form, prefix + AField where JavaBeans names it prefix + aField.
   */
  private static List<String> setMethodNames(final String prefix, final Field field) {
    final List<String> names = new ArrayList<String>();
    names.addAll(appendFieldNamesWithPrefix(prefix, field));
    names.addAll(appendIsNamesWithPrefix(prefix, field));
    names.addAll(appendLombokNamesWithPrefix(prefix, field));
    return names;
  }

  /**
   * Where a candidate accessor name comes from: get, is or set (a JavaBeans or Lombok name), only a validator's getter
   * or setter prefix, or only the field's bare name.
   */
  private enum Kind {
    STANDARD, ADDED_PREFIX, BARE_NAME
  }

  /**
   * A candidate accessor name, and its kind: where it comes from. A bare name gets the checks for methods named after
   * the field, and its rejection is logged at debug: name() is as likely to be anything else as an accessor, while a
   * rejected getX(), isX() or setX(..) still warns. A name a JavaBeans rule also produces, isX() for a boolean isX,
   * keeps that rule's behaviour. A name only a validator's prefix produces is treated as getX() or setX(..) is, but:
   * <ul>
   * <li>it must be static exactly when the field is, and a static one named with a setter prefix that returns an
   * instance of its class is a factory, not a setter. Either rejection is logged at debug, as a bare name's is: a
   * static factory withName(..) is not the setter of a field name, nor a mistake;</li>
   * <li>when abstract, it is passed over for the next name, where an abstract getX(), isX() or setX(..) ends the
   * search: the get/is/set names a class leaves abstract are still its accessors' names, while a prefix the validator
   * adds may name anything.</li>
   * </ul>
   */
  private static final class Candidate {
    private final String name;
    private final Kind kind;

    private Candidate(String name, Kind kind) {
      this.name = name;
      this.kind = kind;
    }

    private static List<Candidate> of(List<String> addedNames, List<String> standardNames, List<String> bareNames,
                                      boolean bareNamesFirst) {
      final Set<String> names = new LinkedHashSet<String>();
      if (bareNamesFirst)
        names.addAll(bareNames);
      names.addAll(addedNames);
      names.addAll(standardNames);
      names.addAll(bareNames);
      final List<Candidate> candidates = new ArrayList<Candidate>(names.size());
      for (String name : names) {
        if (standardNames.contains(name))
          candidates.add(new Candidate(name, Kind.STANDARD));
        else if (addedNames.contains(name))
          candidates.add(new Candidate(name, Kind.ADDED_PREFIX));
        else
          candidates.add(new Candidate(name, Kind.BARE_NAME));
      }
      return candidates;
    }

    /**
     * A method named with a validator's prefix accesses the field only if both are static or both are not. A method
     * named after the field accesses it only if:
     * <ul>
     * <li>both are static or both are not: a static factory defaults() is not the getter of an instance field
     * defaults;</li>
     * <li>it is not private: a private name() is a helper of the class, which no caller outside it can use;</li>
     * <li>no JDK class or interface the class extends declares it: next() of an Iterator and size() of a Collection
     * keep that meaning, whatever the field next or size holds. A record's accessor is the accessor of its component,
     * whatever it implements.</li>
     * </ul>
     */
    private boolean cannotAccess(Selection selection, String accessor, PojoMethod pojoMethod, Field field) {
      if (kind == Kind.STANDARD)
        return false;
      if (pojoMethod.isStatic() != Modifier.isStatic(field.getModifiers()))
        return reject(selection, accessor, pojoMethod, field, "static-ness differs from field=[{3}]");
      if (kind == Kind.ADDED_PREFIX)
        return false;
      if (pojoMethod.isPrivate())
        return reject(selection, accessor, pojoMethod, field, "a private method is not the accessor of field=[{3}]");
      if (!isRecordComponent(field) && JdkDeclaredMethods.declares(field.getDeclaringClass(), pojoMethod.getName(),
          pojoMethod.getParameterTypes()))
        return reject(selection, accessor, pojoMethod, field, "a JDK type declares it, so it is not the accessor of "
            + "field=[{3}]");
      return false;
    }

    /**
     * A static method named with a validator's setter prefix that returns an instance of its class, as withName(..)
     * returning a new instance, is a factory, not the setter of a static field name.
     */
    private boolean isAStaticFactory(Selection selection, PojoMethod pojoMethod, Field field) {
      if (kind != Kind.ADDED_PREFIX || !pojoMethod.isStatic() || pojoMethod.getReturnType() == void.class
          || !pojoMethod.getReturnType().isAssignableFrom(field.getDeclaringClass()))
        return false;
      return reject(selection, "Setter", pojoMethod, field, "a static method that returns an instance of its class is"
          + " a factory, not the setter of field=[{3}]");
    }

    /**
     * Under ValidatorBuilder.withAccessorsCheckedByBytecode(), a getter that never reads the field has another job:
     * size() or getSize() that counts a list's items. The next candidate is tried. Otherwise it is taken, and
     * GetterTester fails it if it does not return the field. A record's accessor is its component's getter.
     */
    private boolean neverReads(Selection selection, PojoMethod pojoMethod, Field field) {
      if (isRecordComponent(field) || !checksByBytecode(field) || FieldUses.reads(field, pojoMethod))
        return false;
      if (kind != Kind.BARE_NAME)
        selection.passedOver(pojoMethod);
      logRejection(selection, "Getter=[{0}] in class=[{1}] rejected: it never reads field=[{2}]", pojoMethod.getName(),
          field.getDeclaringClass().getName(), field.getName());
      return true;
    }

    /**
     * Under ValidatorBuilder.withAccessorsCheckedByBytecode(), a setter that neither writes the field nor makes an
     * instance of its class, as a wither does, has another job: setSize(int) that trims a list. The next candidate is
     * tried. Otherwise it is taken, and SetterTester fails it if it does not store its value.
     */
    private boolean neverWrites(Selection selection, PojoMethod pojoMethod, Field field) {
      if (!checksByBytecode(field) || FieldUses.writes(field, pojoMethod))
        return false;
      if (kind != Kind.BARE_NAME)
        selection.passedOver(pojoMethod);
      logRejection(selection, "Setter=[{0}] in class=[{1}] rejected: it never writes field=[{2}]", pojoMethod.getName(),
          field.getDeclaringClass().getName(), field.getName());
      return true;
    }

    /**
     * A JDK class's accessors, met when a random value is built, are taken as they are: its bytecode is not read, so
     * it may be newer than ASM, and nothing of OpenPojo's is kept for it.
     */
    private static boolean checksByBytecode(Field field) {
      return ScopedConfiguration.currentlyChecksAccessorsByBytecode()
          && !JavaRuntime.isJdkClass(field.getDeclaringClass());
    }

    private static boolean reject(Selection selection, String accessor, PojoMethod pojoMethod, Field field,
                                  String reason) {
      if (selection.logs)
        LoggerFactory.getLogger(PojoMethodFactory.class).debug("{0}=[{1}] in class=[{2}] rejected: " + reason,
            accessor, pojoMethod.getName(), field.getDeclaringClass().getName(), field.getName());
      return true;
    }

    private void logRejection(Selection selection, String message, Object... arguments) {
      if (!selection.logs)
        return;
      if (kind == Kind.BARE_NAME)
        LoggerFactory.getLogger(PojoMethodFactory.class).debug(message, arguments);
      else
        LoggerFactory.getLogger(PojoMethodFactory.class).warn(message, arguments);
    }
  }
}
