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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.log.LoggerFactory;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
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
   * @return true when the method reads the field, itself or through a method of its class it calls (a lambda body
   * included, a constructor not), when it makes or calls an anonymous or nested class of the class, whose class file
   * is not read, or when the class file cannot be read.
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
   * @return true when the method writes the field, itself or as for {@link #reads(Field, String, Class[])}, or when
   * the class file cannot be read.
   */
  public static boolean writes(Field field, String methodName, Class<?>[] parameterTypes) {
    return uses(field, methodName, parameterTypes, true);
  }

  private static boolean uses(Field field, String methodName, Class<?>[] parameterTypes, boolean write) {
    final Class<?> clazz = field.getDeclaringClass();
    final FieldUseFinder finder = new FieldUseFinder(field, write);
    try {
      ClassReaderFactory.getClassReader(clazz).accept(finder, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
    } catch (RuntimeException unreadable) {
      LoggerFactory.getLogger(FieldAccessReader.class).debug(
          "Cannot read the bytecode of class=[{0}], so method=[{1}] is taken to use field=[{2}]: {3}", clazz.getName(),
          methodName, field.getName(), unreadable);
      return true;
    }
    return finder.reaches(methodName, parametersDescriptor(parameterTypes));
  }

  private static String parametersDescriptor(Class<?>[] parameterTypes) {
    final StringBuilder descriptor = new StringBuilder("(");
    for (Class<?> parameterType : parameterTypes)
      descriptor.append(Type.getDescriptor(parameterType));
    return descriptor.append(')').toString();
  }

  /**
   * Notes, for each method of the class, whether it uses the field itself and which methods of the class it calls,
   * lambda bodies included.
   */
  private static final class FieldUseFinder extends ClassVisitor {
    private final String owner;
    private final String fieldName;
    private final String fieldDescriptor;
    private final boolean write;
    private final Map<String, List<String>> calls = new HashMap<String, List<String>>();
    private final Set<String> usersOfTheField = new HashSet<String>();

    private FieldUseFinder(Field field, boolean write) {
      super(Opcodes.ASM9);
      this.owner = Type.getInternalName(field.getDeclaringClass());
      this.fieldName = field.getName();
      this.fieldDescriptor = Type.getDescriptor(field.getType());
      this.write = write;
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                     String[] exceptions) {
      final String method = name + descriptor;
      final List<String> called = new ArrayList<String>();
      calls.put(method, called);
      return new MethodVisitor(Opcodes.ASM9) {
        @Override
        public void visitFieldInsn(int opcode, String insnOwner, String insnName, String insnDescriptor) {
          final boolean writes = opcode == Opcodes.PUTFIELD || opcode == Opcodes.PUTSTATIC;
          if (writes == write && owner.equals(insnOwner) && fieldName.equals(insnName)
              && fieldDescriptor.equals(insnDescriptor))
            usersOfTheField.add(method);
        }

        @Override
        public void visitTypeInsn(int opcode, String type) {
          if (isNested(type))
            usersOfTheField.add(method);
        }

        @Override
        public void visitMethodInsn(int opcode, String insnOwner, String insnName, String insnDescriptor,
                                    boolean isInterface) {
          if (isNested(insnOwner))
            usersOfTheField.add(method);
          noteCall(called, insnOwner, insnName, insnDescriptor);
        }

        @Override
        public void visitInvokeDynamicInsn(String insnName, String insnDescriptor, Handle bootstrapMethod,
                                           Object... bootstrapArguments) {
          for (Object argument : bootstrapArguments)
            if (argument instanceof Handle) {
              final Handle handle = (Handle) argument;
              if (isNested(handle.getOwner()))
                usersOfTheField.add(method);
              noteCall(called, handle.getOwner(), handle.getName(), handle.getDesc());
            }
        }
      };
    }

    /**
     * An anonymous or nested class of the class has a class file of its own, which is not read: a method that makes
     * one, calls it or refers to its method is taken to use the field, as when the class file cannot be read.
     */
    private boolean isNested(String type) {
      return type.startsWith(owner + "$");
    }

    /**
     * A constructor of the class is not followed: what it writes belongs to a new instance, as in a wither.
     */
    private void noteCall(List<String> called, String insnOwner, String insnName, String insnDescriptor) {
      if (owner.equals(insnOwner) && !insnName.startsWith("<"))
        called.add(insnName + insnDescriptor);
    }

    /**
     * @return true when a method with this name and these parameters, or a method of the class it calls, however
     * deep, uses the field.
     */
    private boolean reaches(String methodName, String parametersDescriptor) {
      final Deque<String> toVisit = new ArrayDeque<String>();
      for (String method : calls.keySet())
        if (method.startsWith(methodName + parametersDescriptor))
          toVisit.add(method);
      final Set<String> visited = new HashSet<String>();
      while (!toVisit.isEmpty()) {
        final String method = toVisit.poll();
        if (!visited.add(method) || !calls.containsKey(method))
          continue;
        if (usersOfTheField.contains(method))
          return true;
        toVisit.addAll(calls.get(method));
      }
      return false;
    }
  }
}
