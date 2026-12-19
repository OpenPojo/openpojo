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

import java.lang.reflect.Field;

import com.openpojo.log.LoggerFactory;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * Reads a class's bytecode with ASM to tell whether a method reads or writes a field.
 * <br>
 * This class is internal to OpenPojo and may change. It needs ASM 9 on the classpath.
 */
public final class FieldAccessReader {

  private FieldAccessReader() {
    throw new UnsupportedOperationException(FieldAccessReader.class.getName() + " should not be constructed!");
  }

  /**
   * @param field
   *     a field.
   * @param methodName
   *     the name of a method of the field's class.
   * @param parameterTypes
   *     its parameters. Every method of the class with this name and these parameters is read, whatever it returns, so
   *     a bridge method the compiler added counts as the method it calls.
   * @return true when the method reads the field, or when the class file cannot be read.
   */
  public static boolean reads(Field field, String methodName, Class<?>[] parameterTypes) {
    return uses(field, methodName, parameterTypes, false);
  }

  /**
   * @param field
   *     a field.
   * @param methodName
   *     the name of a method of the field's class.
   * @param parameterTypes
   *     its parameters, as for {@link #reads(Field, String, Class[])}.
   * @return true when the method writes the field, or when the class file cannot be read.
   */
  public static boolean writes(Field field, String methodName, Class<?>[] parameterTypes) {
    return uses(field, methodName, parameterTypes, true);
  }

  private static boolean uses(Field field, String methodName, Class<?>[] parameterTypes, boolean write) {
    final Class<?> clazz = field.getDeclaringClass();
    final FieldUseFinder finder = new FieldUseFinder(field, methodName, parameterTypes, write);
    try {
      ClassReaderFactory.getClassReader(clazz).accept(finder, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
    } catch (RuntimeException unreadable) {
      LoggerFactory.getLogger(FieldAccessReader.class).debug(
          "Cannot read the bytecode of class=[{0}], so method=[{1}] is taken to use field=[{2}]: {3}", clazz.getName(),
          methodName, field.getName(), unreadable);
      return true;
    }
    return finder.found;
  }

  private static final class FieldUseFinder extends ClassVisitor {
    private final String owner;
    private final String fieldName;
    private final String fieldDescriptor;
    private final String methodName;
    private final String parametersDescriptor;
    private final boolean write;
    private boolean found;

    private FieldUseFinder(Field field, String methodName, Class<?>[] parameterTypes, boolean write) {
      super(Opcodes.ASM9);
      this.owner = Type.getInternalName(field.getDeclaringClass());
      this.fieldName = field.getName();
      this.fieldDescriptor = Type.getDescriptor(field.getType());
      this.methodName = methodName;
      this.parametersDescriptor = parametersDescriptor(parameterTypes);
      this.write = write;
    }

    private static String parametersDescriptor(Class<?>[] parameterTypes) {
      final StringBuilder descriptor = new StringBuilder("(");
      for (Class<?> parameterType : parameterTypes)
        descriptor.append(Type.getDescriptor(parameterType));
      return descriptor.append(')').toString();
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                     String[] exceptions) {
      if (found || !name.equals(methodName) || !descriptor.startsWith(parametersDescriptor))
        return null;
      return new MethodVisitor(Opcodes.ASM9) {
        @Override
        public void visitFieldInsn(int opcode, String insnOwner, String insnName, String insnDescriptor) {
          final boolean writes = opcode == Opcodes.PUTFIELD || opcode == Opcodes.PUTSTATIC;
          if (writes == write && owner.equals(insnOwner) && fieldName.equals(insnName)
              && fieldDescriptor.equals(insnDescriptor))
            found = true;
        }
      };
    }
  }
}
