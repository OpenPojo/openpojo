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
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;

import org.objectweb.asm.signature.SignatureVisitor;
import org.objectweb.asm.signature.SignatureWriter;

/**
 * The generic signature of the copy a generated subclass has of a constructor, written from what reflection tells of
 * that constructor: a parameter declared as a List of String stays one. The subclass declares no type variables, so
 * a type variable is written as the class it is bound to, which is Object when it has no bound.
 */
final class ConstructorSignature {

  private ConstructorSignature() {
    throw new UnsupportedOperationException(ConstructorSignature.class.getName() + " should not be constructed!");
  }

  /**
   * @param constructor the constructor that is copied.
   * @return the signature of the copy, or null when it would say no more than the constructor's descriptor: no
   * parameter is generic, or the only generic ones are type variables. Null as well when the constructor's own
   * signature leaves out a parameter the compiler added and there is no telling which one, as for a local class that
   * captures a variable.
   */
  static String of(Constructor<?> constructor) {
    Type[] genericTypes = genericParameterTypes(constructor);
    if (genericTypes.length != constructor.getParameterTypes().length)
      return null;
    SignatureWriter writer = new SignatureWriter();
    for (Type genericType : genericTypes)
      write(writer.visitParameterType(), genericType);
    writer.visitReturnType().visitBaseType('V');
    String signature = writer.toString();
    return signature.equals(org.objectweb.asm.Type.getConstructorDescriptor(constructor)) ? null : signature;
  }

  /**
   * The constructor of an inner member class takes its enclosing instance first, and the signature the compiler
   * writes for it leaves that parameter out: it is put back.
   */
  private static Type[] genericParameterTypes(Constructor<?> constructor) {
    Type[] genericTypes = constructor.getGenericParameterTypes();
    Class<?>[] types = constructor.getParameterTypes();
    if (!isInnerMemberClass(constructor.getDeclaringClass()) || genericTypes.length + 1 != types.length)
      return genericTypes;
    Type[] withEnclosingInstance = new Type[types.length];
    withEnclosingInstance[0] = types[0];
    System.arraycopy(genericTypes, 0, withEnclosingInstance, 1, genericTypes.length);
    return withEnclosingInstance;
  }

  private static boolean isInnerMemberClass(Class<?> type) {
    return type.isMemberClass() && !Modifier.isStatic(type.getModifiers());
  }

  private static void write(SignatureVisitor signature, Type type) {
    if (type instanceof GenericArrayType) {
      write(signature.visitArrayType(), ((GenericArrayType) type).getGenericComponentType());
    } else if (type instanceof ParameterizedType) {
      writeClassAndArguments(signature, (ParameterizedType) type);
      signature.visitEnd();
    } else {
      writeClass(signature, classBoundTo(type));
    }
  }

  private static void writeClass(SignatureVisitor signature, Class<?> type) {
    if (type.isPrimitive()) {
      signature.visitBaseType(org.objectweb.asm.Type.getDescriptor(type).charAt(0));
    } else if (type.isArray()) {
      writeClass(signature.visitArrayType(), type.getComponentType());
    } else {
      signature.visitClassType(org.objectweb.asm.Type.getInternalName(type));
      signature.visitEnd();
    }
  }

  /**
   * A class nested in a generic one is written after it, as in Outer&lt;String&gt;.Inner&lt;Integer&gt;.
   */
  private static void writeClassAndArguments(SignatureVisitor signature, ParameterizedType type) {
    Class<?> rawType = (Class<?>) type.getRawType();
    if (type.getOwnerType() instanceof ParameterizedType) {
      writeClassAndArguments(signature, (ParameterizedType) type.getOwnerType());
      signature.visitInnerClassType(rawType.getSimpleName());
    } else {
      signature.visitClassType(org.objectweb.asm.Type.getInternalName(rawType));
    }
    for (Type argument : type.getActualTypeArguments())
      writeArgument(signature, argument);
  }

  private static void writeArgument(SignatureVisitor signature, Type argument) {
    if (!(argument instanceof WildcardType)) {
      write(signature.visitTypeArgument(SignatureVisitor.INSTANCEOF), argument);
      return;
    }
    WildcardType wildcard = (WildcardType) argument;
    if (wildcard.getLowerBounds().length > 0)
      write(signature.visitTypeArgument(SignatureVisitor.SUPER), wildcard.getLowerBounds()[0]);
    else if (wildcard.getUpperBounds()[0] == Object.class)
      signature.visitTypeArgument();
    else
      write(signature.visitTypeArgument(SignatureVisitor.EXTENDS), wildcard.getUpperBounds()[0]);
  }

  /**
   * @return the class itself, or for a type variable the class its first bound stands for, as the compiler erases it.
   */
  private static Class<?> classBoundTo(Type type) {
    if (type instanceof Class)
      return (Class<?>) type;
    if (type instanceof ParameterizedType)
      return (Class<?>) ((ParameterizedType) type).getRawType();
    return classBoundTo(((TypeVariable<?>) type).getBounds()[0]);
  }
}
