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

import java.lang.reflect.Array;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.HashMap;
import java.util.Map;

final class ReturnTypes {

  private ReturnTypes() {
    throw new UnsupportedOperationException(ReturnTypes.class.getName() + " should not be constructed!");
  }

  /**
   * @param method          a method the type declares or inherits.
   * @param type            the class a subclass is generated for.
   * @param inTypesPackage  true when the subclass is defined in the type's runtime package.
   * @return the class the method returns on that type: the class its type variable is bound to in the type's
   * hierarchy, or the erased return type when the variable is unbound or bound to a class the subclass cannot name.
   */
  static Class<?> of(Method method, Class<?> type, boolean inTypesPackage) {
    Class<?> erased = method.getReturnType();
    Class<?> bound = toClass(resolve(method.getGenericReturnType(), bindingsOf(type)));
    if (bound == null || !erased.isAssignableFrom(bound) || !isNameable(bound, type, inTypesPackage))
      return erased;
    return bound;
  }

  private static Type resolve(Type type, Map<TypeVariable<?>, Type> bindings) {
    Type resolved = type;
    while (resolved instanceof TypeVariable && bindings.containsKey(resolved))
      resolved = bindings.get(resolved);
    if (resolved instanceof GenericArrayType) {
      Class<?> component = toClass(resolve(((GenericArrayType) resolved).getGenericComponentType(), bindings));
      return component == null ? null : Array.newInstance(component, 0).getClass();
    }
    return resolved;
  }

  private static Class<?> toClass(Type type) {
    if (type instanceof Class)
      return (Class<?>) type;
    if (type instanceof ParameterizedType)
      return (Class<?>) ((ParameterizedType) type).getRawType();
    return null;
  }

  private static Map<TypeVariable<?>, Type> bindingsOf(Class<?> type) {
    Map<TypeVariable<?>, Type> bindings = new HashMap<TypeVariable<?>, Type>();
    bind(type, bindings);
    return bindings;
  }

  private static void bind(Type type, Map<TypeVariable<?>, Type> bindings) {
    Class<?> raw = toClass(type);
    if (raw == null)
      return;
    if (type instanceof ParameterizedType) {
      TypeVariable<?>[] variables = raw.getTypeParameters();
      Type[] arguments = ((ParameterizedType) type).getActualTypeArguments();
      for (int index = 0; index < variables.length; index++)
        bindings.put(variables[index], arguments[index]);
    }
    bind(raw.getGenericSuperclass(), bindings);
    for (Type anInterface : raw.getGenericInterfaces())
      bind(anInterface, bindings);
  }

  /**
   * @param candidate      a class the generated subclass names in its code.
   * @param type           the class a subclass is generated for.
   * @param inTypesPackage true when the subclass is defined in the type's runtime package.
   * @return true when the subclass may name the candidate: a primitive, a class whose class file is public (one
   * declared public, or a protected nested class), or a class in the subclass's own runtime package.
   */
  static boolean isNameable(Class<?> candidate, Class<?> type, boolean inTypesPackage) {
    Class<?> element = candidate;
    while (element.isArray())
      element = element.getComponentType();
    return element.isPrimitive() || isPublicInItsClassFile(element.getModifiers())
        || (inTypesPackage && RuntimePackage.same(element, type));
  }

  static boolean isPublicInItsClassFile(int modifiers) {
    return (modifiers & (Modifier.PUBLIC | Modifier.PROTECTED)) != 0;
  }
}
