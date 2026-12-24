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

package com.openpojo.reflection.internal.bytecode.asm;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.openpojo.reflection.exception.ReflectionException;

/**
 * What a generated subclass of a class holds: the abstract methods it implements and the constructors it copies, each
 * with its generic signature. A class no subclass can extend is refused, with a message that says why and what to do
 * instead.
 */
final class SubClassPlan {
  private static final String HOW_TO_SKIP_IT = "leave it out of validation with FilterNonConcrete if it is the class"
      + " under test, or register a RandomGenerator for it with RandomFactory.addRandomGenerator if it is the type of a"
      + " field or argument";

  private final Class<?> parentClass;
  private final List<Method> abstractMethods;
  private final boolean inParentPackage;
  private final List<Constructor<?>> callableConstructors;
  private final Map<Constructor<?>, String> signatures = new HashMap<Constructor<?>, String>();

  private SubClassPlan(Class<?> parentClass, List<Method> abstractMethods, boolean inParentPackage) {
    this.parentClass = parentClass;
    this.abstractMethods = abstractMethods;
    this.inParentPackage = inParentPackage;
    this.callableConstructors = callableConstructors();
  }

  /**
   * @param parentClass the class to extend.
   * @param definer     where the subclass will be defined.
   * @return the plan for the subclass.
   * @throws ReflectionException when no subclass defined there can extend the class.
   */
  static SubClassPlan of(Class<?> parentClass, SubClassDefiner definer) {
    List<Method> abstractMethods = AbstractMethods.of(parentClass);
    SubClassPlan plan = new SubClassPlan(parentClass, abstractMethods, definer.isInParentPackage());
    plan.refuseIfUnimplementable();
    plan.refuseIfItNeedsThePackage(definer.whyOutsideParentPackage());
    plan.refuseIfNoConstructorIsCallable();
    plan.writeSignaturesOrRefuseAMissingType();
    return plan;
  }

  Class<?> getParentClass() {
    return parentClass;
  }

  List<Method> getAbstractMethods() {
    return abstractMethods;
  }

  boolean isInParentPackage() {
    return inParentPackage;
  }

  /**
   * @return the constructors of the class that the subclass can call, in the order the JVM lists them.
   */
  List<Constructor<?>> getCallableConstructors() {
    return callableConstructors;
  }

  /**
   * @param constructor one of the constructors the subclass can call.
   * @return the generic signature of its copy, null when the copy needs none.
   */
  String getSignatureOf(Constructor<?> constructor) {
    return signatures.get(constructor);
  }

  private List<Constructor<?>> callableConstructors() {
    List<Constructor<?>> callable = new ArrayList<Constructor<?>>();
    for (Constructor<?> constructor : parentClass.getDeclaredConstructors())
      if (isCallable(constructor))
        callable.add(constructor);
    return callable;
  }

  private boolean isCallable(Constructor<?> constructor) {
    int modifiers = constructor.getModifiers();
    return isCallableFromItsPackage(constructor)
        && (inParentPackage || Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers));
  }

  private static boolean isCallableFromItsPackage(Constructor<?> constructor) {
    return !constructor.isSynthetic() && !Modifier.isPrivate(constructor.getModifiers());
  }

  private void refuseIfUnimplementable() {
    for (Method method : abstractMethods) {
      if (RuntimePackage.isPackagePrivate(method.getModifiers())
          && !RuntimePackage.same(method.getDeclaringClass(), parentClass))
        throw refusal("abstract method [" + describe(method) + "] is package-private in package ["
            + RuntimePackage.of(method.getDeclaringClass()) + "], so only a class in that package can implement it",
            "Test a concrete subclass of it instead, and " + HOW_TO_SKIP_IT);
      if (!ReturnTypes.isNameable(method.getReturnType(), parentClass, true))
        throw refusal("abstract method [" + describe(method) + "] returns [" + method.getReturnType().getName()
            + "], which is not public outside package [" + RuntimePackage.of(method.getReturnType()) + "]",
            "Test a concrete subclass of it instead, and " + HOW_TO_SKIP_IT);
    }
  }

  private void refuseIfItNeedsThePackage(String whyOutsideParentPackage) {
    if (inParentPackage)
      return;
    List<String> needs = new ArrayList<String>();
    if (!RuntimePackage.isPublicInItsClassFile(parentClass.getModifiers()))
      needs.add("it is not public");
    for (Method method : abstractMethods) {
      if (RuntimePackage.isPackagePrivate(method.getModifiers()))
        needs.add("abstract method [" + describe(method) + "] is package-private");
      if (!ReturnTypes.isNameable(method.getReturnType(), parentClass, false))
        needs.add("abstract method [" + describe(method) + "] returns [" + method.getReturnType().getName()
            + "], which is not public");
    }
    if (!hasCallableConstructor() && hasConstructorCallableFromItsPackage())
      needs.add("its constructors are package-private");
    if (!needs.isEmpty())
      throw refusal(join(needs) + ", so the subclass must be in package [" + RuntimePackage.of(parentClass)
          + "], and it cannot be: " + whyOutsideParentPackage, "Otherwise, " + HOW_TO_SKIP_IT);
  }

  private void refuseIfNoConstructorIsCallable() {
    if (!hasCallableConstructor())
      throw refusal("it has no constructor a subclass can call: all of them are private",
          "Add one that is not private, or " + HOW_TO_SKIP_IT);
  }

  private void writeSignaturesOrRefuseAMissingType() {
    for (Constructor<?> constructor : callableConstructors)
      try {
        signatures.put(constructor, ConstructorSignature.of(constructor));
      } catch (TypeNotPresentException missing) {
        throw refusal("constructor [" + constructor + "] names [" + missing.typeName()
            + "], which is not on the test classpath", "Put it there, or " + HOW_TO_SKIP_IT);
      }
  }

  private boolean hasCallableConstructor() {
    return !callableConstructors.isEmpty();
  }

  private boolean hasConstructorCallableFromItsPackage() {
    for (Constructor<?> constructor : parentClass.getDeclaredConstructors())
      if (isCallableFromItsPackage(constructor))
        return true;
    return false;
  }

  private ReflectionException refusal(String reason, String remedy) {
    return ReflectionException.getInstance("Cannot generate a subclass of [" + parentClass.getName() + "]: " + reason
        + ". " + remedy + ".");
  }

  private static String describe(Method method) {
    StringBuilder description = new StringBuilder(method.getDeclaringClass().getName()).append('.')
        .append(method.getName()).append('(');
    Class<?>[] parameterTypes = method.getParameterTypes();
    for (int index = 0; index < parameterTypes.length; index++)
      description.append(index == 0 ? "" : ", ").append(parameterTypes[index].getSimpleName());
    return description.append(')').toString();
  }

  private static String join(List<String> parts) {
    StringBuilder joined = new StringBuilder();
    for (int index = 0; index < parts.size(); index++)
      joined.append(index == 0 ? "" : index == parts.size() - 1 ? " and " : ", ").append(parts.get(index));
    return joined.toString();
  }
}
