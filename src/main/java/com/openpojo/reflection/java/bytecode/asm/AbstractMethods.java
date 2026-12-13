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

package com.openpojo.reflection.java.bytecode.asm;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.objectweb.asm.Type;

final class AbstractMethods {

  private AbstractMethods() {
    throw new UnsupportedOperationException(AbstractMethods.class.getName() + " should not be constructed!");
  }

  /**
   * @param type an abstract class.
   * @return the methods a concrete subclass of the type must implement: the abstract methods it declares or inherits
   * from a superclass, and the interface methods no class in its hierarchy implements and no single default provides.
   * A package-private method is overridden only from its own runtime package, so two methods of one name and
   * descriptor can both be listed.
   */
  static List<Method> of(Class<?> type) {
    Map<String, List<Method>> classMethods = mostSpecificClassMethods(type);
    List<Method> abstractMethods = new ArrayList<Method>();
    for (List<Method> declarations : classMethods.values())
      for (Method method : declarations)
        if (Modifier.isAbstract(method.getModifiers()))
          abstractMethods.add(method);

    for (List<Method> declarations : interfaceMethodsNoClassDeclares(type, classMethods.keySet()).values()) {
      List<Method> mostSpecific = mostSpecific(declarations);
      if (countDefaults(mostSpecific) != 1)
        abstractMethods.add(mostSpecific.get(0));
    }
    return abstractMethods;
  }

  private static Map<String, List<Method>> mostSpecificClassMethods(Class<?> type) {
    Map<String, List<Method>> methods = new LinkedHashMap<String, List<Method>>();
    for (Class<?> current = type; current != null; current = current.getSuperclass())
      for (Method method : current.getDeclaredMethods())
        if (isInherited(method))
          addUnlessOverridden(method, methods);
    return methods;
  }

  private static void addUnlessOverridden(Method method, Map<String, List<Method>> methods) {
    List<Method> lowerDeclarations = methods.get(key(method));
    if (lowerDeclarations == null) {
      lowerDeclarations = new ArrayList<Method>();
      methods.put(key(method), lowerDeclarations);
    }
    for (Method lowerDeclaration : lowerDeclarations)
      if (overrides(lowerDeclaration, method))
        return;
    lowerDeclarations.add(method);
  }

  private static boolean overrides(Method lowerDeclaration, Method method) {
    return !isPackagePrivate(method.getModifiers())
        || RuntimePackage.same(lowerDeclaration.getDeclaringClass(), method.getDeclaringClass());
  }

  static boolean isPackagePrivate(int modifiers) {
    return (modifiers & (Modifier.PUBLIC | Modifier.PROTECTED | Modifier.PRIVATE)) == 0;
  }

  private static Map<String, List<Method>> interfaceMethodsNoClassDeclares(Class<?> type, Set<String> classMethodKeys) {
    Map<String, List<Method>> methods = new LinkedHashMap<String, List<Method>>();
    for (Class<?> anInterface : interfacesOf(type))
      for (Method method : anInterface.getDeclaredMethods()) {
        String key = key(method);
        if (!isInherited(method) || classMethodKeys.contains(key))
          continue;
        List<Method> declarations = methods.get(key);
        if (declarations == null) {
          declarations = new ArrayList<Method>();
          methods.put(key, declarations);
        }
        declarations.add(method);
      }
    return methods;
  }

  private static Set<Class<?>> interfacesOf(Class<?> type) {
    Set<Class<?>> interfaces = new LinkedHashSet<Class<?>>();
    for (Class<?> current = type; current != null; current = current.getSuperclass())
      addWithTheirSuperInterfaces(current.getInterfaces(), interfaces);
    return interfaces;
  }

  private static void addWithTheirSuperInterfaces(Class<?>[] candidates, Set<Class<?>> interfaces) {
    for (Class<?> anInterface : candidates)
      if (interfaces.add(anInterface))
        addWithTheirSuperInterfaces(anInterface.getInterfaces(), interfaces);
  }

  private static List<Method> mostSpecific(List<Method> declarations) {
    List<Method> mostSpecific = new ArrayList<Method>();
    for (Method declaration : declarations)
      if (!isRedeclaredInASubInterface(declaration, declarations))
        mostSpecific.add(declaration);
    return mostSpecific;
  }

  private static boolean isRedeclaredInASubInterface(Method declaration, List<Method> declarations) {
    Class<?> declaringInterface = declaration.getDeclaringClass();
    for (Method other : declarations) {
      Class<?> otherInterface = other.getDeclaringClass();
      if (otherInterface != declaringInterface && declaringInterface.isAssignableFrom(otherInterface))
        return true;
    }
    return false;
  }

  private static int countDefaults(List<Method> declarations) {
    int defaults = 0;
    for (Method declaration : declarations)
      if (!Modifier.isAbstract(declaration.getModifiers()))
        defaults++;
    return defaults;
  }

  private static boolean isInherited(Method method) {
    int modifiers = method.getModifiers();
    return !Modifier.isStatic(modifiers) && !Modifier.isPrivate(modifiers);
  }

  private static String key(Method method) {
    return method.getName() + Type.getMethodDescriptor(method);
  }
}
