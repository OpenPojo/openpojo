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
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.reflection.exception.ReflectionException;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * Reads a class's bytecode with ASM to tell whether a method reads a field. Each class file is read once, the first
 * time one of its methods is asked about; what is kept for the class is made of JDK types only, so it does not keep
 * OpenPojo's class loader alive.
 * <br>
 * This class is internal to OpenPojo and may change. It needs ASM 9 on the classpath.
 */
public final class FieldAccessReader {
  /**
   * Among a method's fields, stands for every field: the method uses a nested class. As a method, it holds the fields
   * set to a constant.
   */
  private static final String EVERY_FIELD = "*";
  private static final ClassValue<Map<String, Set<String>>> FIELD_READS = new ClassValue<Map<String, Set<String>>>() {
    @Override
    protected Map<String, Set<String>> computeValue(Class<?> type) {
      final FieldReads fieldReads = new FieldReads(Type.getInternalName(type));
      ClassReaderFactory.getClassReader(type).accept(fieldReads, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
      return fieldReads.byMethod();
    }
  };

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
   * is not read, or when the field is set to a constant, which the compiler puts in its place wherever it is read.
   * @throws ReflectionException
   *     when the class file cannot be read, as for a class defined at run time.
   */
  public static boolean reads(Field field, String methodName, Class<?>[] parameterTypes) {
    final Class<?> clazz = field.getDeclaringClass();
    final Map<String, Set<String>> fieldReads;
    try {
      fieldReads = FIELD_READS.get(clazz);
    } catch (RuntimeException unreadable) {
      throw ReflectionException.getInstance("Cannot read the bytecode of class [" + clazz.getName() + "] to tell"
          + " whether [" + methodName + "] reads field [" + field.getName() + "]", unreadable);
    }
    final String fieldKey = field.getName() + ':' + Type.getDescriptor(field.getType());
    if (fieldReads.get(EVERY_FIELD).contains(fieldKey))
      return true;
    final String nameAndParameters = methodName + parametersDescriptor(parameterTypes);
    for (Map.Entry<String, Set<String>> method : fieldReads.entrySet())
      if (method.getKey().startsWith(nameAndParameters)
          && (method.getValue().contains(fieldKey) || method.getValue().contains(EVERY_FIELD)))
        return true;
    return false;
  }

  /**
   * @return what is kept for the class once it is read.
   */
  static Object keptFor(Class<?> clazz) {
    return FIELD_READS.get(clazz);
  }

  private static String parametersDescriptor(Class<?>[] parameterTypes) {
    final StringBuilder descriptor = new StringBuilder("(");
    for (Class<?> parameterType : parameterTypes)
      descriptor.append(Type.getDescriptor(parameterType));
    return descriptor.append(')').toString();
  }

  /**
   * Notes, for each method of the class, which fields of the class it reads itself, whether it uses an anonymous or
   * nested class of the class, and which methods of the class it calls, lambda bodies included; and which fields are
   * set to a constant.
   */
  private static final class FieldReads extends ClassVisitor {
    private final String owner;
    private final Map<String, List<String>> calls = new HashMap<String, List<String>>();
    private final Map<String, Set<String>> fieldsRead = new HashMap<String, Set<String>>();
    private final Set<String> usersOfNestedClasses = new HashSet<String>();
    private final Set<String> constants = new HashSet<String>();

    private FieldReads(String owner) {
      super(Opcodes.ASM9);
      this.owner = owner;
    }

    /**
     * A final field of a primitive type or String set to a constant has its value in the class file: the compiler puts
     * that value where the field is read, so no instruction reads it.
     */
    @Override
    public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
      if (value != null)
        constants.add(name + ':' + descriptor);
      return null;
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                     String[] exceptions) {
      final String method = name + descriptor;
      final List<String> called = new ArrayList<String>();
      final Set<String> read = new HashSet<String>();
      calls.put(method, called);
      fieldsRead.put(method, read);
      return new MethodVisitor(Opcodes.ASM9) {
        @Override
        public void visitFieldInsn(int opcode, String insnOwner, String insnName, String insnDescriptor) {
          if ((opcode == Opcodes.GETFIELD || opcode == Opcodes.GETSTATIC) && owner.equals(insnOwner))
            read.add(insnName + ':' + insnDescriptor);
        }

        @Override
        public void visitTypeInsn(int opcode, String type) {
          if (isNested(type))
            usersOfNestedClasses.add(method);
        }

        @Override
        public void visitMethodInsn(int opcode, String insnOwner, String insnName, String insnDescriptor,
                                    boolean isInterface) {
          if (isNested(insnOwner))
            usersOfNestedClasses.add(method);
          noteCall(called, insnOwner, insnName, insnDescriptor);
        }

        @Override
        public void visitInvokeDynamicInsn(String insnName, String insnDescriptor, Handle bootstrapMethod,
                                           Object... bootstrapArguments) {
          for (Object argument : bootstrapArguments)
            if (argument instanceof Handle) {
              final Handle handle = (Handle) argument;
              if (isNested(handle.getOwner()))
                usersOfNestedClasses.add(method);
              noteCall(called, handle.getOwner(), handle.getName(), handle.getDesc());
            }
        }
      };
    }

    /**
     * An anonymous or nested class of the class has a class file of its own, which is not read: a method that makes
     * one, calls it or refers to its method is taken to read every field.
     */
    private boolean isNested(String type) {
      return type.startsWith(owner + "$");
    }

    /**
     * A constructor of the class is not followed: it works on a new instance, not the one the method is called on.
     */
    private void noteCall(List<String> called, String insnOwner, String insnName, String insnDescriptor) {
      if (owner.equals(insnOwner) && !insnName.startsWith("<"))
        called.add(insnName + insnDescriptor);
    }

    /**
     * @return for each method of the class, the fields it reads, itself or through the methods of the class it calls
     * however deep, {@code EVERY_FIELD} when one of them uses a nested class; and under {@code EVERY_FIELD}, the
     * fields set to a constant.
     */
    private Map<String, Set<String>> byMethod() {
      final Map<String, Set<String>> byMethod = new HashMap<String, Set<String>>();
      for (String method : calls.keySet())
        byMethod.put(method, Collections.unmodifiableSet(reachedFrom(method)));
      byMethod.put(EVERY_FIELD, Collections.unmodifiableSet(constants));
      return Collections.unmodifiableMap(byMethod);
    }

    private Set<String> reachedFrom(String start) {
      final Set<String> reached = new HashSet<String>();
      final Deque<String> toVisit = new ArrayDeque<String>();
      toVisit.add(start);
      final Set<String> visited = new HashSet<String>();
      while (!toVisit.isEmpty()) {
        final String method = toVisit.poll();
        if (!visited.add(method) || !calls.containsKey(method))
          continue;
        if (usersOfNestedClasses.contains(method))
          reached.add(EVERY_FIELD);
        reached.addAll(fieldsRead.get(method));
        toVisit.addAll(calls.get(method));
      }
      return reached;
    }
  }
}
