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

package com.openpojo.reflection;

import java.lang.annotation.Annotation;
import java.util.List;

import com.openpojo.reflection.internal.runtime.JavaTypes;

/**
 * This Interface defines the contract published by PojoClass implementations.
 * The idea is to give an easy and flexible way to work with application POJO classes.
 *
 * @author oshoukry
 */
public interface PojoClass extends PojoElement, Accessible {

  /**
   * Check if PojoClass wraps an interface.
   *
   * @return true if this PojoClass wraps an interface.
   */
  boolean isInterface();

  /**
   * Check if PojoClass wraps an abstract.
   *
   * @return true if this PojoClass wraps an abstract class.
   */
  boolean isAbstract();

  /**
   * Check if PojoClass wraps a concrete (i.e. can be instantiated).
   *
   * @return true if this PojoClass wraps a concrete class.
   */
  boolean isConcrete();

  /**
   * Check if PojoClass wraps an enum.
   *
   * @return true if this PojoClass wraps an enum type.
   */
  boolean isEnum();

  /**
   * Check if PojoClass wraps a record (Java 16+).
   *
   * @return true if this PojoClass wraps a record; always false on Java 8 to 15.
   */
  default boolean isRecord() {
    return JavaTypes.isRecord(getClazz());
  }

  /**
   * Check if PojoClass wraps a sealed class or interface (Java 17+).
   *
   * @return true if this PojoClass wraps a sealed type; always false on Java 8 to 16.
   */
  default boolean isSealed() {
    return JavaTypes.isSealed(getClazz());
  }

  /**
   * Check if PojoClass wraps an array.
   *
   * @return true if this PojoClass wraps an array class.
   */
  boolean isArray();

  /**
   * Check if PojoClass wraps a final class.
   *
   * @return true if this PojoClass wraps a final class.
   */
  boolean isFinal();

  /**
   * @return true if this PojoField is synthetic (i.e. jdk compiler generated).
   */
  boolean isSynthetic();

  /**
   * Get all PojoFields defined in the class.
   *
   * @return the pojoFields
   */
  List<PojoField> getPojoFields();

  /**
   * Get the PojoFields this class inherits from all its supertypes: the same as
   * {@code getInheritedPojoFields(Object.class, filters)}, except that it also works on a primitive, which inherits
   * none. This includes the fields of JDK superclasses; {@link #getInheritedPojoFields(Class, PojoFieldFilter...)}
   * says how to leave them out.
   *
   * @param filters
   *     the filters every field kept must pass; none, a null array or a null filter leaves the fields as they are.
   * @return the inherited PojoFields, in the order {@link #getInheritedPojoFields(Class, PojoFieldFilter...)} gives
   * them; an empty list if none. The list can not be modified.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when a supertype the walk reaches cannot be read, as when one of its fields or methods names a type that is
   *     missing at run time.
   */
  default List<PojoField> getInheritedPojoFields(final PojoFieldFilter... filters) {
    return InheritedFields.inherited(this, filters);
  }

  /**
   * Get the PojoFields this class inherits from its superclasses up to upTo, and from all their interfaces. The walk
   * goes from a type to each of its interfaces, in the order the type declares them, each followed by its own
   * supertypes, and then to its superclass: depth-first, in the order the JVM looks a field name up. Each type's fields
   * come as its {@link #getPojoFields()} lists them, and a type reached twice, as an interface both a class and its
   * superclass implement, is listed once, where it is first reached. Every field met is kept: static, private and
   * synthetic fields, the constants of interfaces, the fields of JDK classes, and a field shadowed by one of a
   * subtype, kept beside it.
   * <p>
   * upTo stops only the superclasses: the walk goes on to a superclass while it is still upTo or a subtype of it, so
   * for a class, up to and including that class, and for an interface, up to the last class that implements it,
   * however it comes to. The interfaces of every class walked, this class included, are walked to the top of their
   * tree, whatever upTo is; those of a superclass past upTo are not reached. So the result is always the start of the
   * whole walk, and Object gives all of it. For an interface, whose supertypes are all interfaces, upTo leaves the walk
   * as it is. To leave the fields of interfaces out, pass a filter such as
   * {@code field -> !field.getDeclaringPojoClass().isInterface()}.
   * <p>
   * The fields of a JDK superclass, such as the {@code modCount} of an {@code AbstractList}, can not be reached from
   * JDK 16 unless its package is opened: their {@link PojoField#isAccessible()} is false, and getting or setting them
   * throws. To leave them out, stop at your own topmost class with upTo; to keep only the fields you can reach, on
   * any JDK, pass the filter {@code PojoField::isAccessible}.
   *
   * @param upTo
   *     the type to stop at: this class or one of its supertypes.
   * @param filters
   *     the filters every field kept must pass; none, a null array or a null filter leaves the fields as they are.
   * @return the inherited PojoFields, in the order of the walk; an empty list if none. The list can not be modified.
   * @throws IllegalArgumentException
   *     when upTo is null, or neither this class nor one of its supertypes. A bare {@code null} argument is a null
   *     filter array for the overload without upTo, which filters nothing; a null upTo needs the
   *     {@code (Class<?>) null} cast.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when a supertype the walk reaches cannot be read, as when one of its fields or methods names a type that is
   *     missing at run time. A superclass past upTo is not read, so it does not matter whether it can be.
   */
  default List<PojoField> getInheritedPojoFields(final Class<?> upTo, final PojoFieldFilter... filters) {
    return InheritedFields.inheritedUpTo(this, upTo, filters);
  }

  /**
   * Get the PojoFields this class declares, then those it inherits from all its supertypes, JDK superclasses
   * included; {@link #getInheritedPojoFields(Class, PojoFieldFilter...)} says how to leave those out.
   *
   * @param filters
   *     the filters every field kept must pass; none, a null array or a null filter leaves the fields as they are.
   * @return {@link #getPojoFields()} followed by {@link #getInheritedPojoFields(PojoFieldFilter...)}, filtered. The
   * list can not be modified.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when a supertype the walk reaches cannot be read, as when one of its fields or methods names a type that is
   *     missing at run time.
   */
  default List<PojoField> getAllPojoFields(final PojoFieldFilter... filters) {
    return InheritedFields.all(this, filters);
  }

  /**
   * Get the PojoFields this class declares, then those {@link #getInheritedPojoFields(Class, PojoFieldFilter...)}
   * gives for upTo: from its superclasses up to upTo, and from the whole interface tree of every class walked.
   *
   * @param upTo
   *     the type to stop at: this class or one of its supertypes.
   * @param filters
   *     the filters every field kept must pass; none, a null array or a null filter leaves the fields as they are.
   * @return {@link #getPojoFields()} followed by {@link #getInheritedPojoFields(Class, PojoFieldFilter...)}, filtered.
   * The list can not be modified.
   * @throws IllegalArgumentException
   *     when upTo is null, or neither this class nor one of its supertypes. A bare {@code null} argument is a null
   *     filter array for the overload without upTo, which filters nothing; a null upTo needs the
   *     {@code (Class<?>) null} cast.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when a supertype the walk reaches cannot be read, as when one of its fields or methods names a type that is
   *     missing at run time. A superclass past upTo is not read, so it does not matter whether it can be.
   */
  default List<PojoField> getAllPojoFields(final Class<?> upTo, final PojoFieldFilter... filters) {
    return InheritedFields.allUpTo(this, upTo, filters);
  }

  /**
   * Get all PojoFields annotated with given annotation.
   *
   * @param annotation
   *     the annotation to use for lookup.
   * @return the list of fields that are annotated with given annotation.
   */
  List<PojoField> getPojoFieldsAnnotatedWith(Class<? extends Annotation> annotation);

  /**
   * Get all PojoMethods defined in the class;
   *
   * @return the list of all methods defined in class, this includes constructors and synthetically added methods by the
   * compiler. The constructors come first, in the order of {@link #getPojoConstructors()}.
   */
  List<PojoMethod> getPojoMethods();

  /**
   * Get all PojoMethods annotated with given annotation
   *
   * @param annotation
   *     the annotation to use for lookup.
   * @return a list of methods that are annotated with given annotation.
   */
  List<PojoMethod> getPojoMethodsAnnotatedWith(Class<? extends Annotation> annotation);

  /**
   * Get all Constructors defined in the class.
   *
   * @return the list of constructors, in the same order on every JVM start. Those that do not take their own class
   * or an array of it come before those that do, such as a copy constructor. Each group goes fewest parameters first,
   * and those with the same number by the names of their parameter types as {@link Class#getName()} gives them:
   * {@code java.lang.String} before {@code java.math.BigDecimal}, and an array, whose name begins with {@code [},
   * before both.
   */
  List<PojoMethod> getPojoConstructors();

  /**
   * If this is a nested class, get enclosing class.
   *
   * @return the enclosing class' PojoClass, or null.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when the enclosing class cannot be read, as when one of its fields or methods names a type that is missing at
   *     run time.
   */
  PojoClass getEnclosingClass();

  /**
   * Checks to see if class extends/implements a certain type.
   *
   * @param type
   *     The type in question.
   * @return True if class is subclass or implements an interface, otherwise false.
   */
  boolean extendz(final Class<?> type);

  /**
   * Return the super class of the class represented by this PojoClass class.
   *
   * @return PojoClass representing the super class of this class or null if none exist.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when the super class cannot be read, as when one of its fields or methods names a type that is missing at
   *     run time.
   */
  PojoClass getSuperClass();

  /**
   * Returns a list of all interfaces implemented by the class represented by this PojoClass.
   *
   * @return The list of interfaces implemented by the class wrapped by this PojoClass.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when an interface cannot be read, as when one of its fields or methods names a type that is missing at
   *     run time.
   */
  List<PojoClass> getInterfaces();

  /**
   * Get Enclosing Package
   *
   * @return the package that has this class is part of.
   */
  PojoPackage getPackage();

  /**
   * This method returns the underlying class represented by this instance.
   *
   * @return The class type wrapped by this PojoClass.
   */
  Class<?> getClazz();

  /**
   * Checks whether this class is declared inside another class.
   *
   * @return true for a nested class, static or inner, local or anonymous; false for a top-level class.
   */
  boolean isNestedClass();

  /**
   * Check if PojoClass wraps a static class.
   * This would be true for example when a class is defined as nested and is declared static.
   *
   * @return true if this PojoClass wraps a static class.
   */
  boolean isStatic();

  /**
   * Copy the fields this class declares that have both a getter and a setter from one instance to another, through
   * those accessors. Other fields, inherited ones included, are left as they are.
   *
   * @param from
   *     The Instance to copy from.
   * @param to
   *     The Instance to copy to.
   */
  void copy(final Object from, final Object to);

  /**
   * This method converts a pojoClass instance's contents to a string.
   * This method can serve as a good delegate for all toString().
   * <br>
   * A static field holding an instance of the declaring class shows the class name and identity hash alone,
   * e.g. {@code com.example.Money [@1b2c: ...]}. This does not count as printing the object in full.
   * An object already being printed or printed in full earlier in this call also uses the short form.
   * It does not matter which PojoClass printed it: an instance printed through its parent's PojoClass and then
   * through its own, while another object is being printed, is printed in full by the first of the two alone.
   *
   * @param instance
   *     The instance to print the contents out of.
   * @return String representation of the instance.
   */
  String toString(Object instance);

  /**
   * This method returns the location from which this class was loaded: the URI of its class file as text, such as
   * {@code file:///project/target/classes/com/example/Person.class}, or
   * {@code file:///libs/example.jar!/com/example/Person.class} for a class in a jar.
   *
   * @return The URI of this class's class file, as a String.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when the class file cannot be located: a JDK class such as {@code String} has no class loader to ask, and a
   *     class made at run time, such as a proxy, has no class file.
   */
  String getSourcePath();

}
