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

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Type;

import static org.objectweb.asm.Opcodes.*;

/**
 * Makes a generated method keep the first random value it returns, in a field of its own, and return that value on
 * every later call to the same instance. A value that changed on each call would make, for example, an AbstractList
 * whose size() is generated loop for ever in its hashCode().
 */
final class StableStubValue extends MethodVisitor {
  private static final String RANDOM_FACTORY = "com/openpojo/random/RandomFactory";
  private static final String GET_RANDOM_VALUE = "getRandomValue";
  private static final String GET_RANDOM_VALUE_DESC = "(Ljava/lang/Class;)Ljava/lang/Object;";
  private static final String OPTIONAL = "java/util/Optional";
  private static final String OPTIONAL_DESC = "L" + OPTIONAL + ";";

  private final ClassVisitor classVisitor;
  private final String generatedClassName;
  private final String fieldName;
  private final Object[] locals;
  private final boolean writesFrames;
  private boolean fieldDeclared;

  /**
   * @param methodVisitor      where the method is written.
   * @param classVisitor       where the field keeping the value is declared, the first time the method asks for one.
   * @param generatedClassName the internal name of the generated class.
   * @param fieldName          a name no other field of the generated class has.
   * @param desc               the method's descriptor.
   * @param classVersion       the generated class's version; stack map frames are written from Java 6 on.
   */
  StableStubValue(MethodVisitor methodVisitor, ClassVisitor classVisitor, String generatedClassName, String fieldName,
                  String desc, int classVersion) {
    super(ASM9, methodVisitor);
    this.classVisitor = classVisitor;
    this.generatedClassName = generatedClassName;
    this.fieldName = fieldName;
    this.locals = localsOnEntry(generatedClassName, desc);
    this.writesFrames = (classVersion & 0xFFFF) >= V1_6;
  }

  /**
   * Replaces the call for a random value, with the Class on the stack, by one that asks for it only when the field is
   * still empty. The field holds an Optional, so a null value is kept too.
   */
  @Override
  public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean isInterface) {
    if (opcode != INVOKESTATIC || !RANDOM_FACTORY.equals(owner) || !GET_RANDOM_VALUE.equals(name)
        || !GET_RANDOM_VALUE_DESC.equals(desc)) {
      super.visitMethodInsn(opcode, owner, name, desc, isInterface);
      return;
    }
    declareField();
    Label kept = new Label();
    Label done = new Label();
    super.visitVarInsn(ALOAD, 0);
    super.visitFieldInsn(GETFIELD, generatedClassName, fieldName, OPTIONAL_DESC);
    super.visitInsn(DUP);
    super.visitJumpInsn(IFNONNULL, kept);
    super.visitInsn(POP);
    super.visitMethodInsn(opcode, owner, name, desc, isInterface);
    super.visitMethodInsn(INVOKESTATIC, OPTIONAL, "ofNullable", "(Ljava/lang/Object;)" + OPTIONAL_DESC, false);
    super.visitInsn(DUP);
    super.visitVarInsn(ALOAD, 0);
    super.visitInsn(SWAP);
    super.visitFieldInsn(PUTFIELD, generatedClassName, fieldName, OPTIONAL_DESC);
    super.visitJumpInsn(GOTO, done);
    super.visitLabel(kept);
    frame(Type.getInternalName(Class.class), OPTIONAL);
    super.visitInsn(SWAP);
    super.visitInsn(POP);
    super.visitLabel(done);
    frame(OPTIONAL);
    super.visitInsn(ACONST_NULL);
    super.visitMethodInsn(INVOKEVIRTUAL, OPTIONAL, "orElse", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
  }

  private void declareField() {
    if (fieldDeclared)
      return;
    classVisitor.visitField(ACC_PRIVATE | ACC_TRANSIENT | ACC_SYNTHETIC, fieldName, OPTIONAL_DESC, null, null)
        .visitEnd();
    fieldDeclared = true;
  }

  private void frame(Object... stack) {
    if (writesFrames)
      super.visitFrame(F_FULL, locals.length, locals, stack.length, stack);
  }

  /**
   * The locals of an instance method on entry, as a stack map frame lists them: this, then one entry per parameter.
   */
  private static Object[] localsOnEntry(String generatedClassName, String desc) {
    Type[] parameters = Type.getArgumentTypes(desc);
    Object[] locals = new Object[parameters.length + 1];
    locals[0] = generatedClassName;
    for (int index = 0; index < parameters.length; index++)
      locals[index + 1] = frameType(parameters[index]);
    return locals;
  }

  private static Object frameType(Type type) {
    switch (type.getSort()) {
      case Type.BOOLEAN:
      case Type.CHAR:
      case Type.BYTE:
      case Type.SHORT:
      case Type.INT:
        return INTEGER;
      case Type.FLOAT:
        return FLOAT;
      case Type.LONG:
        return LONG;
      case Type.DOUBLE:
        return DOUBLE;
      default:
        return type.getInternalName();
    }
  }
}
