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
 * Reads a class's bytecode with ASM to tell whether a method reads or writes a field. Each class file is read once,
 * the first time one of its methods is asked about; what is kept for the class is made of JDK types only, so it does
 * not keep OpenPojo's class loader alive.
 * <br>
 * This class is internal to OpenPojo and may change. It needs ASM 9 on the classpath.
 */
public final class FieldAccessReader {
  /** Among the fields a method reads or writes, stands for every field. */
  private static final String EVERY_FIELD = "*";
  /** Keys the fields set to a constant. */
  private static final String CONSTANTS = "constants";
  private static final String READS = "reads ";
  private static final String WRITES = "writes ";
  /** How ASM's ClassReader starts its message for a class file newer than it reads, followed by the version. */
  private static final String UNSUPPORTED_CLASS_FILE = "Unsupported class file ";

  private static final ClassValue<Map<String, Set<String>>> FIELD_ACCESSES =
      new ClassValue<Map<String, Set<String>>>() {
        @Override
        protected Map<String, Set<String>> computeValue(Class<?> type) {
          final FieldAccesses fieldAccesses = new FieldAccesses(Type.getInternalName(type));
          ClassReaderFactory.getClassReader(type)
              .accept(fieldAccesses, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
          return fieldAccesses.byMethod();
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
   * included, a constructor not), when it calls a class of its nest that may reach the instance, whose class file is
   * not read, or when the field is set to a constant, which the compiler puts in its place wherever it is read.
   * @throws ReflectionException
   *     when the class file cannot be read, as for a class defined at run time.
   */
  public static boolean reads(Field field, String methodName, Class<?>[] parameterTypes) {
    final Map<String, Set<String>> fieldAccesses = of(field, methodName, "reads");
    return fieldAccesses.get(CONSTANTS).contains(key(field))
        || uses(fieldAccesses, READS, field, methodName, parameterTypes);
  }

  /**
   * @param field
   *     a field.
   * @param methodName
   *     the name of a method of the field's class.
   * @param parameterTypes
   *     its parameters, as for {@link #reads(Field, String, Class[])}.
   * @return true when the method writes the field, on any instance of the class, itself or through a method of its
   * class it calls (a lambda body included, a constructor not); when it makes an instance of the class, as a wither
   * that returns a copy with the value does; or when it calls a class of its nest that may reach the instance, whose
   * class file is not read.
   * @throws ReflectionException
   *     when the class file cannot be read, as for a class defined at run time.
   */
  public static boolean writes(Field field, String methodName, Class<?>[] parameterTypes) {
    return uses(of(field, methodName, "writes"), WRITES, field, methodName, parameterTypes);
  }

  /**
   * @return what is kept for the class once it is read.
   */
  static Object keptFor(Class<?> clazz) {
    return FIELD_ACCESSES.get(clazz);
  }

  private static Map<String, Set<String>> of(Field field, String methodName, String use) {
    final Class<?> clazz = field.getDeclaringClass();
    try {
      return FIELD_ACCESSES.get(clazz);
    } catch (RuntimeException unreadable) {
      throw ReflectionException.getInstance("Cannot read the bytecode of class [" + clazz.getName() + "] to tell"
          + " whether [" + methodName + "] " + use + " field [" + field.getName() + "]" + why(unreadable), unreadable);
    }
  }

  /**
   * @return the first number in ASM's message, "Unsupported class file major version 99" or "... version 99.0".
   */
  private static String majorVersionIn(String message) {
    int start = 0;
    while (start < message.length() && !Character.isDigit(message.charAt(start)))
      start++;
    int end = start;
    while (end < message.length() && Character.isDigit(message.charAt(end)))
      end++;
    return message.substring(start, end);
  }

  /**
   * ASM reads class files up to the version it was released with: ASM 9.0 stops at Java 16's.
   */
  private static String why(Throwable unreadable) {
    for (Throwable cause = unreadable; cause != null; cause = cause.getCause()) {
      final String message = cause.getMessage();
      if (cause instanceof IllegalArgumentException && message != null && message.startsWith(UNSUPPORTED_CLASS_FILE))
        return ": its class file is version [" + majorVersionIn(message) + "], newer than ASM ["
            + ASMDetector.getInstance().getVersion().getVersion() + "] reads. Put a later ASM 9 (org.ow2.asm:asm) on"
            + " the classpath";
    }
    return "";
  }

  private static boolean uses(Map<String, Set<String>> fieldAccesses, String use, Field field, String methodName,
                              Class<?>[] parameterTypes) {
    final String fieldKey = key(field);
    final String method = use + methodName + parametersDescriptor(parameterTypes);
    for (Map.Entry<String, Set<String>> accesses : fieldAccesses.entrySet())
      if (accesses.getKey().startsWith(method)
          && (accesses.getValue().contains(fieldKey) || accesses.getValue().contains(EVERY_FIELD)))
        return true;
    return false;
  }

  private static String key(Field field) {
    return field.getName() + ':' + Type.getDescriptor(field.getType());
  }

  private static String parametersDescriptor(Class<?>[] parameterTypes) {
    final StringBuilder descriptor = new StringBuilder("(");
    for (Class<?> parameterType : parameterTypes)
      descriptor.append(Type.getDescriptor(parameterType));
    return descriptor.append(')').toString();
  }

  /**
   * Notes, for each method of the class, which fields of the class it reads and writes itself, whether it calls a class
   * of its nest that may reach the instance or makes an instance of the class, and which methods of the class it
   * calls, lambda bodies included; and which fields are set to a constant.
   */
  private static final class FieldAccesses extends ClassVisitor {
    private final String owner;
    private final Map<String, List<String>> calls = new HashMap<String, List<String>>();
    private final Map<String, Set<String>> fieldsRead = new HashMap<String, Set<String>>();
    private final Map<String, Set<String>> fieldsWritten = new HashMap<String, Set<String>>();
    private final Set<String> constants = new HashSet<String>();
    private final Set<String> staticMembers = new HashSet<String>();
    private String topLevel;

    private FieldAccesses(String owner) {
      super(Opcodes.ASM9);
      this.owner = owner;
      this.topLevel = topLevelOf(owner);
    }

    @Override
    public void visitNestHost(String nestHost) {
      topLevel = nestHost;
    }

    /**
     * The class file names every nested class it refers to, before its methods: a static member class cannot reach an
     * instance of the class it is nested in unless it is handed one.
     */
    @Override
    public void visitInnerClass(String name, String outerName, String innerName, int access) {
      if ((access & Opcodes.ACC_STATIC) != 0 && outerName != null)
        staticMembers.add(name);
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
      final Set<String> written = new HashSet<String>();
      calls.put(method, called);
      fieldsRead.put(method, read);
      fieldsWritten.put(method, written);
      return new MethodVisitor(Opcodes.ASM9) {
        @Override
        public void visitFieldInsn(int opcode, String insnOwner, String insnName, String insnDescriptor) {
          if (!owner.equals(insnOwner))
            return;
          if (opcode == Opcodes.GETFIELD || opcode == Opcodes.GETSTATIC)
            read.add(insnName + ':' + insnDescriptor);
          else
            written.add(insnName + ':' + insnDescriptor);
        }

        /**
         * Making an instance of a class of the nest runs no code until its constructor is called, as a call.
         */
        @Override
        public void visitTypeInsn(int opcode, String type) {
          if (opcode == Opcodes.NEW && owner.equals(type))
            written.add(EVERY_FIELD);
        }

        @Override
        public void visitMethodInsn(int opcode, String insnOwner, String insnName, String insnDescriptor,
                                    boolean isInterface) {
          if (mayUseTheInstance(insnOwner, insnDescriptor))
            usesEveryField(read, written);
          noteCall(called, insnOwner, insnName, insnDescriptor);
        }

        @Override
        public void visitInvokeDynamicInsn(String insnName, String insnDescriptor, Handle bootstrapMethod,
                                           Object... bootstrapArguments) {
          for (Object argument : bootstrapArguments)
            if (argument instanceof Handle) {
              final Handle handle = (Handle) argument;
              if (mayUseTheInstance(handle.getOwner(), handle.getDesc()))
                usesEveryField(read, written);
              else if (owner.equals(handle.getOwner()) && "<init>".equals(handle.getName()))
                written.add(EVERY_FIELD);
              noteCall(called, handle.getOwner(), handle.getName(), handle.getDesc());
            }
        }
      };
    }

    /**
     * The classes nested in one top-level class may use one another's fields, and each has a class file of its own,
     * which is not read. A call of one of them, or a reference to its method, is taken to read and write every field
     * when it may reach the instance: an inner, local or anonymous class, which holds the instance it was made by; the
     * class the class is nested in; or any of them handed an instance of the class. A static nested class, as a value
     * type or an enum, is not otherwise taken to use the class's fields: casting to it or calling its methods runs
     * none of the class's code.
     */
    private boolean mayUseTheInstance(String type, String descriptor) {
      return !type.equals(owner) && (type.equals(topLevel) || type.startsWith(topLevel + "$"))
          && (!staticMembers.contains(type) || descriptor.substring(0, descriptor.indexOf(')') + 1)
          .contains("L" + owner + ";"));
    }

    /**
     * The top-level class of a nested one is its nest host, which a class file of Java 11 or later names. Before, it
     * is the name up to the first $ after the package: a top-level class may have a $ in its package or start with one.
     */
    private static String topLevelOf(String internalName) {
      final int nested = internalName.indexOf('$', internalName.lastIndexOf('/') + 2);
      return nested < 0 ? internalName : internalName.substring(0, nested);
    }

    private static void usesEveryField(Set<String> read, Set<String> written) {
      read.add(EVERY_FIELD);
      written.add(EVERY_FIELD);
    }

    /**
     * A constructor of the class is not followed: it works on a new instance, not the one the method is called on.
     */
    private void noteCall(List<String> called, String insnOwner, String insnName, String insnDescriptor) {
      if (owner.equals(insnOwner) && !insnName.startsWith("<"))
        called.add(insnName + insnDescriptor);
    }

    /**
     * @return for each method of the class, under {@code READS} and {@code WRITES} + the method, the fields it reads or
     * writes, itself or through the methods of the class it calls however deep, or {@code EVERY_FIELD}; and under
     * {@code CONSTANTS}, the fields set to a constant.
     */
    private Map<String, Set<String>> byMethod() {
      final Map<String, Set<String>> byMethod = new HashMap<String, Set<String>>();
      for (String method : calls.keySet()) {
        byMethod.put(READS + method, Collections.unmodifiableSet(reachedFrom(method, fieldsRead)));
        byMethod.put(WRITES + method, Collections.unmodifiableSet(reachedFrom(method, fieldsWritten)));
      }
      byMethod.put(CONSTANTS, Collections.unmodifiableSet(constants));
      return Collections.unmodifiableMap(byMethod);
    }

    private Set<String> reachedFrom(String start, Map<String, Set<String>> fieldsUsed) {
      final Set<String> reached = new HashSet<String>();
      final Deque<String> toVisit = new ArrayDeque<String>();
      toVisit.add(start);
      final Set<String> visited = new HashSet<String>();
      while (!toVisit.isEmpty()) {
        final String method = toVisit.poll();
        if (!visited.add(method) || !calls.containsKey(method))
          continue;
        reached.addAll(fieldsUsed.get(method));
        toVisit.addAll(calls.get(method));
      }
      return reached;
    }
  }
}
