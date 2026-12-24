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

package com.openpojo.reflection.internal.bytecode.asm.sample;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Dumps a class with the class file version given, as compiled for that Java release: one for Java 5 or older has no
 * stack map frames.
 *
 * <pre>
 * public abstract class AnAbstractClass {
 *   public abstract Object value();
 *   public abstract int count();
 * }
 * </pre>
 */
public class AnAbstractClassDumper implements Opcodes {
  public static byte[] dump(String className, int classVersion) {
    ClassWriter cw = new ClassWriter(0);
    cw.visit(classVersion, ACC_PUBLIC + ACC_SUPER + ACC_ABSTRACT, className.replace('.', '/'), null, "java/lang/Object",
        null);

    MethodVisitor mv = cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
    mv.visitCode();
    mv.visitVarInsn(ALOAD, 0);
    mv.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
    mv.visitInsn(RETURN);
    mv.visitMaxs(1, 1);
    mv.visitEnd();

    cw.visitMethod(ACC_PUBLIC + ACC_ABSTRACT, "value", "()Ljava/lang/Object;", null, null).visitEnd();
    cw.visitMethod(ACC_PUBLIC + ACC_ABSTRACT, "count", "()I", null, null).visitEnd();
    cw.visitEnd();
    return cw.toByteArray();
  }
}
