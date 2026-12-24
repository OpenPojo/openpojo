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

package com.openpojo.reflection.internal.bytecode.asm;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import com.openpojo.reflection.internal.bytecode.asm.method.MethodHandler;
import com.openpojo.reflection.internal.bytecode.asm.method.MethodHandlerFactory;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Type;

import static org.objectweb.asm.Opcodes.*;

/**
 * Writes the subclass of a class. What it needs to know of the class it asks reflection, so the class file is not
 * read: a class file newer than the ASM on the classpath reads, or a class that has none, makes no difference.
 */
final class SubClassCreator {
  /**
   * Java 8's, which every JVM OpenPojo runs on loads, whatever release the class it extends was compiled for.
   */
  private static final int CLASS_VERSION = V1_8;
  private static final String CONSTRUCTOR = "<init>";

  private final ClassWriter cw;
  private final SubClassPlan plan;
  private final String parentInternalName;
  private final String generatedClassName;

  private SubClassCreator(String generatedClassName, SubClassPlan plan) {
    this.cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
    this.generatedClassName = generatedClassName;
    this.plan = plan;
    this.parentInternalName = Type.getInternalName(plan.getParentClass());
  }

  /**
   * @param generatedClassName the internal name the subclass is given.
   * @param plan             what the subclass holds.
   * @return the class file of the subclass.
   */
  static byte[] bytesOf(String generatedClassName, SubClassPlan plan) {
    return new SubClassCreator(generatedClassName, plan).create();
  }

  private byte[] create() {
    cw.visit(CLASS_VERSION, ACC_PUBLIC + ACC_SUPER, generatedClassName, null, parentInternalName, null);
    copyConstructors();
    implementAbstractMethods();
    cw.visitEnd();
    return cw.toByteArray();
  }

  /**
   * Copies the constructors the subclass can call, each as a public one that passes its arguments on.
   */
  private void copyConstructors() {
    for (Constructor<?> constructor : plan.getCallableConstructors()) {
      String desc = Type.getConstructorDescriptor(constructor);
      String[] exceptions = internalNames(constructor.getExceptionTypes());
      generate(cw.visitMethod(ACC_PUBLIC, CONSTRUCTOR, desc, plan.getSignatureOf(constructor), exceptions),
          CONSTRUCTOR, desc, desc, exceptions);
    }
  }

  /**
   * Implements every abstract method the class declares or inherits. An implementation has no generic signature: the
   * subclass declares no type variables, and its body already returns the class a variable is bound to. It returns
   * the same value on every call to the same instance.
   */
  private void implementAbstractMethods() {
    Set<String> implemented = new HashSet<String>();
    for (Method method : plan.getAbstractMethods()) {
      String desc = Type.getMethodDescriptor(method);
      if (!implemented.add(method.getName() + desc))
        continue;
      Class<?> returnType = ReturnTypes.of(method, plan.getParentClass(), plan.isInParentPackage());
      String bodyDesc = Type.getMethodDescriptor(Type.getType(returnType), Type.getArgumentTypes(method));
      String[] exceptions = internalNames(method.getExceptionTypes());
      MethodVisitor mv = cw.visitMethod(ACC_PUBLIC, method.getName(), desc, null, exceptions);
      generate(new StableStubValue(mv, cw, generatedClassName, "openpojo$value" + implemented.size(), bodyDesc),
          method.getName(), desc, bodyDesc, exceptions);
    }
  }

  private void generate(MethodVisitor mv, String name, String desc, String bodyDesc, String[] exceptions) {
    String returnTypeClass = Type.getReturnType(bodyDesc).getClassName();
    MethodHandler handler = MethodHandlerFactory.getInstance().getHandler(name + desc, name, returnTypeClass);
    handler.generateMethod(mv, parentInternalName, generatedClassName, ACC_PUBLIC, name, bodyDesc, null, exceptions);
  }

  private static String[] internalNames(Class<?>[] types) {
    String[] internalNames = new String[types.length];
    for (int index = 0; index < types.length; index++)
      internalNames[index] = Type.getInternalName(types[index]);
    return internalNames;
  }
}
