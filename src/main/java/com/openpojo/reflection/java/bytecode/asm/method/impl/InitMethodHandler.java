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

package com.openpojo.reflection.java.bytecode.asm.method.impl;

import com.openpojo.reflection.java.Java;
import com.openpojo.reflection.java.bytecode.asm.method.MethodHandler;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import static org.objectweb.asm.Opcodes.INVOKESPECIAL;
import static org.objectweb.asm.Opcodes.RETURN;

/**
 * @author oshoukry
 */
public class InitMethodHandler implements MethodHandler {
  public void generateMethod(MethodVisitor methodVisitor,
                             String abstractClassName,
                             String generatedClassName,
                             int access,
                             String name,
                             String desc,
                             String signature,
                             String[] exceptions) {

    prepareParametersToPassToSuper(desc, methodVisitor);

    methodVisitor.visitMethodInsn(INVOKESPECIAL,
        abstractClassName.replace(Java.PACKAGE_DELIMITER, Java.PATH_DELIMITER),
        "<init>",
        desc,
        false);
    methodVisitor.visitInsn(RETURN);
    methodVisitor.visitMaxs(0, 0);
    methodVisitor.visitEnd();
  }

  /**
   * Loads this and every argument, each from its own slot: a long or double takes two.
   */
  private void prepareParametersToPassToSuper(String description, MethodVisitor methodVisitor) {
    methodVisitor.visitCode();
    methodVisitor.visitVarInsn(Opcodes.ALOAD, 0);

    int slot = 1;
    for (Type argumentType : Type.getArgumentTypes(description)) {
      methodVisitor.visitVarInsn(argumentType.getOpcode(Opcodes.ILOAD), slot);
      slot += argumentType.getSize();
    }
  }
}
