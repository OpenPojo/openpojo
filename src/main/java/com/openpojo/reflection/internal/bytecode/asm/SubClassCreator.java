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

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.internal.bytecode.asm.method.MethodHandler;
import com.openpojo.reflection.internal.bytecode.asm.method.MethodHandlerFactory;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Type;

import static org.objectweb.asm.Opcodes.*;

class SubClassCreator extends ClassVisitor {

  private static final Logger LOGGER = LoggerFactory.getLogger(SubClassCreator.class);
  private final ClassWriter cw;
  private final SubClassPlan plan;
  private String className;
  private int classVersion;
  private final String generateWithName;

  SubClassCreator(ClassWriter cw, String generateWithName, SubClassPlan plan) {
    super(ASM9);
    this.cw = cw;
    this.generateWithName = generateWithName;
    this.plan = plan;
  }

  /**
   * Called when a class is visited. This is the method called first
   */
  @Override
  public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
    LOGGER.debug("Visiting class: " + name);
    this.className = name;
    this.classVersion = version;
    LOGGER.debug("Class Major Version: " + version);
    cw.visit(version, ACC_PUBLIC + ACC_SUPER, generateWithName, null, name, null);

    LOGGER.debug("Super class: " + superName);
    LOGGER.debug("Generating new Class with name:" + generateWithName);
    super.visit(version, access, name, signature, superName, interfaces);
  }

  /**
   * Copies the constructors the subclass can call.
   */
  @Override
  public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
    LOGGER.debug("Method: " + name + " access:" + access + " desc:" + desc + " signature:" + signature + " exceptions:" +
        Arrays.toString(exceptions));
    if (name.equals("<init>") && plan.isCallable(access))
      generate(cw.visitMethod(ACC_PUBLIC, name, desc, signature, exceptions), name, desc, desc, signature,
          exceptions);
    return super.visitMethod(access, name, desc, signature, exceptions);
  }

  /**
   * Implements every abstract method the class declares or inherits. An implementation has no generic signature: the
   * subclass declares no type variables, and its body already returns the class a variable is bound to. It returns
   * the same value on every call to the same instance.
   */
  @Override
  public void visitEnd() {
    Set<String> implemented = new HashSet<String>();
    for (Method method : plan.getAbstractMethods()) {
      String desc = Type.getMethodDescriptor(method);
      if (!implemented.add(method.getName() + desc))
        continue;
      Class<?> returnType = ReturnTypes.of(method, plan.getParentClass(), plan.isInParentPackage());
      String bodyDesc = Type.getMethodDescriptor(Type.getType(returnType), Type.getArgumentTypes(method));
      String[] exceptions = internalNames(method.getExceptionTypes());
      MethodVisitor mv = cw.visitMethod(ACC_PUBLIC, method.getName(), desc, null, exceptions);
      generate(new StableStubValue(mv, cw, generateWithName, "openpojo$value" + implemented.size(), bodyDesc,
          classVersion), method.getName(), desc, bodyDesc, null, exceptions);
    }
    super.visitEnd();
  }

  private void generate(MethodVisitor mv, String name, String desc, String bodyDesc, String signature,
                        String[] exceptions) {
    String returnTypeClass = Type.getReturnType(bodyDesc).getClassName();
    MethodHandler handler = MethodHandlerFactory.getInstance().getHandler(name + desc, name, returnTypeClass);
    handler.generateMethod(mv, className, generateWithName, ACC_PUBLIC, name, bodyDesc, signature, exceptions);
  }

  private static String[] internalNames(Class<?>[] types) {
    String[] internalNames = new String[types.length];
    for (int index = 0; index < types.length; index++)
      internalNames[index] = Type.getInternalName(types[index]);
    return internalNames;
  }
}
